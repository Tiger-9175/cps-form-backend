package avicit.form.datagovernance.service;
import com.baomidou.dynamic.datasource.annotation.DS;

import avicit.form.datagovernance.common.DataGovernanceException;
import avicit.form.datagovernance.common.SqlIdentifierValidator;
import avicit.form.datagovernance.common.base.BaseServiceImpl;
import avicit.form.datagovernance.dao.ProfilingTaskMapper;
import avicit.form.datagovernance.entity.ProfilingColumnResult;
import avicit.form.datagovernance.entity.ProfilingTask;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 数据画像任务服务（P1 建设：真实列级画像统计）
 *
 * <p>runProfiling 基于 Oracle 数据字典读取列清单，对目标表执行动态 SQL
 * 列级统计（行数/去重/空值/零值），并计算质量评分，形成画像闭环。</p>
 *
 * @author datagovernance Team
 * @since 2026-08-31
 */
@Service
@DS("lcqd")
public class ProfilingTaskServiceImpl extends BaseServiceImpl<ProfilingTaskMapper, ProfilingTask> implements IProfilingTaskService {

    private static final Logger log = LoggerFactory.getLogger(ProfilingTaskServiceImpl.class);

    private static final DateTimeFormatter DTF = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    /** 每批统计的最大列数（Oracle 单条 SQL 表达式数量保护） */
    private static final int BATCH_SIZE = 20;

    /** 数值类型前缀（决定是否统计零值） */
    private static final String[] NUMERIC_PREFIXES = {
            "NUMBER", "INTEGER", "INT", "FLOAT", "DECIMAL", "DOUBLE", "REAL",
            "BINARY_DOUBLE", "BINARY_FLOAT", "NUMERIC", "SMALLINT", "BIGINT"
    };

    /** LOB 大对象类型前缀（不支持 DISTINCT 聚合；LONG 连 COUNT 也不支持） */
    private static final String[] LOB_PREFIXES = {"CLOB", "NCLOB", "BLOB", "LONG"};

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private IProfilingColumnResultService columnResultService;

    @Override
    public Map<String, Object> runProfiling(String tableName, String tablespace) {
        if (tableName == null || tableName.trim().isEmpty()) {
            throw new IllegalArgumentException("tableName 不能为空");
        }
        String table = tableName.trim().toUpperCase();
        SqlIdentifierValidator.validate(table);
        // 入参 tablespace 语义兼容：前端传的是表空间名（schema/tree 的 ts.name），
        // 而数据字典按 OWNER 查询，需先反查真实 schema owner；
        // 若入参本身就是合法 owner（历史调用方），resolveOwner 会直接命中。
        String owner = resolveOwner(tablespace, table);
        if (owner == null) {
            throw new DataGovernanceException("未找到表 " + table
                    + " 所属 schema（owner），请确认表存在且当前用户可访问");
        }

        // 1. 创建任务（RUNNING）
        ProfilingTask task = new ProfilingTask();
        task.setTableName(table);
        task.setStatus("RUNNING");
        task.setStartTime(LocalDateTime.now().format(DTF));
        task.setCreateTime(LocalDateTime.now().format(DTF));
        save(task);

        List<ProfilingColumnResult> results = new ArrayList<>();
        try {
            // 2. 读取列清单（数据字典）
            List<Map<String, Object>> cols = fetchColumns(owner, table);
            task.setTotalColumns(cols.size());
            if (cols.isEmpty()) {
                throw new IllegalStateException("未找到表 "
                        + (owner != null ? owner + "." : "") + table + " 的列信息");
            }

            // 3. 表总行数（一次统计，供后续批次复用）
            long totalRows = queryTotalRows(owner, table);
            task.setTotalRows(totalRows);

            // 4. 分批统计各列指标
            int idx = 0;
            for (int batchStart = 0; batchStart < cols.size(); batchStart += BATCH_SIZE) {
                int batchEnd = Math.min(batchStart + BATCH_SIZE, cols.size());
                List<Map<String, Object>> batch = cols.subList(batchStart, batchEnd);
                Map<String, Object> row = queryBatchStats(owner, table, batch, idx);
                for (int i = 0; i < batch.size(); i++) {
                    Map<String, Object> col = batch.get(i);
                    results.add(buildColumnResult(task.getId(), col, row, idx + i, totalRows));
                }
                idx += batch.size();
            }

            // 5. 批量写入列结果
            for (ProfilingColumnResult r : results) {
                columnResultService.save(r);
            }

            // 6. 完成任务
            task.setStatus("COMPLETED");
            task.setCompletedColumns(results.size());
            task.setEndTime(LocalDateTime.now().format(DTF));
            updateById(task);
            log.info("画像分析完成: table={}, owner={}, columns={}, totalRows={}",
                    table, owner, results.size(), totalRows);
        } catch (Exception e) {
            log.error("画像分析失败: table=" + table + ", owner=" + owner, e);
            task.setStatus("FAILED");
            task.setErrorMsg(e.getMessage());
            task.setCompletedColumns(results.size());
            task.setEndTime(LocalDateTime.now().format(DTF));
            try {
                updateById(task);
            } catch (Exception ex) {
                log.error("画像失败状态落库异常: taskId=" + task.getId(), ex);
            }
            throw e;
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("task", task);
        result.put("columns", results);
        return result;
    }

    /** 读取目标表列清单（数据字典） */
    private List<Map<String, Object>> fetchColumns(String owner, String table) {
        if (owner == null) {
            return jdbcTemplate.queryForList(
                    "SELECT COLUMN_NAME, DATA_TYPE, DATA_LENGTH FROM USER_TAB_COLUMNS "
                            + "WHERE TABLE_NAME = ? ORDER BY COLUMN_ID", table);
        }
        return jdbcTemplate.queryForList(
                "SELECT COLUMN_NAME, DATA_TYPE, DATA_LENGTH FROM ALL_TAB_COLUMNS "
                        + "WHERE OWNER = ? AND TABLE_NAME = ? ORDER BY COLUMN_ID", owner, table);
    }

    /**
     * 解析表所属 schema owner（兼容 owner 与表空间名两种入参语义）。
     *
     * <p>前端 DataProfilingView 传参来自 /schema/tree 的表空间名（如 SYSAUX），
     * 而数据字典列清单/表名限定需真实 OWNER，故三级降级解析：</p>
     * <ol>
     *   <li>入参本身即合法 OWNER（历史调用方直接传 owner）→ 直接命中</li>
     *   <li>入参为表空间名 → 按 TABLE_NAME + TABLESPACE_NAME 反查 OWNER</li>
     *   <li>无入参 / 前两级失败 → 全局按表名查（排除系统内置 schema，取第一个）</li>
     * </ol>
     *
     * @return 解析到的 schema owner；找不到返回 null
     */
    private String resolveOwner(String ownerHint, String table) {
        String hint = (ownerHint != null && !ownerHint.trim().isEmpty())
                ? ownerHint.trim().toUpperCase() : null;
        if (hint != null) {
            // 1) hint 本身即 owner
            List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                    "SELECT 1 FROM ALL_TABLES WHERE OWNER = ? AND TABLE_NAME = ? AND ROWNUM = 1",
                    hint, table);
            if (!rows.isEmpty()) {
                return hint;
            }
            // 2) hint 为表空间名 → 反查 owner
            rows = jdbcTemplate.queryForList(
                    "SELECT OWNER FROM ALL_TABLES WHERE TABLE_NAME = ? AND TABLESPACE_NAME = ? AND ROWNUM = 1",
                    table, hint);
            if (!rows.isEmpty()) {
                return String.valueOf(rows.get(0).get("OWNER"));
            }
            return null;
        }
        // 3) 无 hint：全局按表名查（排除系统内置 schema）
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                "SELECT OWNER FROM ALL_TABLES WHERE TABLE_NAME = ? "
                        + "AND OWNER NOT IN ('SYS','SYSTEM','OUTLN','DBSNMP','MDSYS','ORDSYS','XDB',"
                        + "'CTXSYS','WMSYS','APPQOSSYS','OJVMSYS','GGSYS','AUDSYS') AND ROWNUM = 1",
                table);
        return rows.isEmpty() ? null : String.valueOf(rows.get(0).get("OWNER"));
    }

    /** 查询表总行数 */
    private long queryTotalRows(String owner, String table) {
        String qualified = (owner != null ? "\"" + owner + "\"." : "") + "\"" + table + "\"";
        try {
            Long n = jdbcTemplate.queryForObject(
                    "SELECT COUNT(1) FROM " + qualified, Long.class);
            return n == null ? 0L : n;
        } catch (Exception e) {
            log.warn("表行数统计失败: " + qualified, e);
            return 0L;
        }
    }

    /**
     * 对一批列构建并执行统计 SQL。
     * 表达式别名规则：C_{globalIdx}_NONNULL / _DIST / _NULL / _ZERO
     */
    private Map<String, Object> queryBatchStats(String owner, String table,
                                                List<Map<String, Object>> batch, int startIdx) {
        StringBuilder sb = new StringBuilder("SELECT ");
        for (int i = 0; i < batch.size(); i++) {
            String colName = (String) batch.get(i).get("COLUMN_NAME");
            String dataType = String.valueOf(batch.get(i).get("DATA_TYPE")).toUpperCase();
            int gi = startIdx + i;
            // CLOB/NCLOB/BLOB/LONG 大对象：COUNT 与 COUNT(DISTINCT) 均不支持（实测 ORA-00932），
            // 相关统计以字面量 0 占位，仅保留合法的 IS NULL 统计
            boolean lob = isLobType(dataType);
            if (i > 0) sb.append(", ");
            if (lob) {
                sb.append("0 AS C_").append(gi).append("_NONNULL, ");
                sb.append("0 AS C_").append(gi).append("_DIST, ");
            } else {
                sb.append("COUNT(\"").append(colName).append("\") AS C_").append(gi).append("_NONNULL, ");
                sb.append("COUNT(DISTINCT \"").append(colName).append("\") AS C_").append(gi).append("_DIST, ");
            }
            sb.append("SUM(CASE WHEN \"").append(colName).append("\" IS NULL THEN 1 ELSE 0 END) AS C_")
                    .append(gi).append("_NULL");
            if (isNumericType(dataType)) {
                sb.append(", SUM(CASE WHEN \"").append(colName)
                        .append("\" = 0 THEN 1 ELSE 0 END) AS C_").append(gi).append("_ZERO");
            }
        }
        sb.append(" FROM ").append(owner != null ? "\"" + owner + "\"." : "").append("\"").append(table).append("\"");
        String sql = sb.toString();
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(sql);
        return rows.isEmpty() ? new LinkedHashMap<>() : rows.get(0);
    }

    /** 组装单列画像结果并计算质量评分 */
    private ProfilingColumnResult buildColumnResult(Long taskId, Map<String, Object> col,
                                                    Map<String, Object> row, int idx, long totalRows) {
        String colName = (String) col.get("COLUMN_NAME");
        String dataType = String.valueOf(col.get("DATA_TYPE")).toUpperCase();
        boolean numeric = isNumericType(dataType);

        long nonNull = toLong(row.get("C_" + idx + "_NONNULL"));
        long distinct = toLong(row.get("C_" + idx + "_DIST"));
        long nullCnt = toLong(row.get("C_" + idx + "_NULL"));
        long zeroCnt = numeric ? toLong(row.get("C_" + idx + "_ZERO")) : 0L;

        double nullRate = totalRows > 0 ? round2(nullCnt * 100.0 / totalRows) : 0.0;
        double zeroRate = totalRows > 0 ? round2(zeroCnt * 100.0 / totalRows) : 0.0;
        double score = calcQualityScore(totalRows, distinct, nullRate, zeroRate);

        ProfilingColumnResult r = new ProfilingColumnResult();
        r.setTaskId(taskId);
        r.setColumnName(colName);
        r.setDataType(dataType);
        r.setTotalCount(totalRows);
        r.setDistinctCount(distinct);
        r.setNullCount(nullCnt);
        r.setNullRate(nullRate);
        r.setZeroCount(zeroCnt);
        r.setZeroRate(zeroRate);
        r.setEmptyCount(nullCnt);
        r.setEmptyRate(nullRate);
        r.setQualityScore(score);
        r.setCreateTime(LocalDateTime.now().format(DTF));
        return r;
    }

    /**
     * 列质量评分模型（0~100，越高越好）：
     * 100 起扣 —— 空值率扣分(≤40) + 零值率扣分(≤20) + 重复率扣分(≤30)
     */
    private double calcQualityScore(long totalRows, long distinct, double nullRate, double zeroRate) {
        double score = 100.0;
        score -= Math.min(nullRate * 1.5, 40.0);
        score -= Math.min(zeroRate * 1.0, 20.0);
        if (totalRows > 0 && distinct > 0) {
            double dupRate = 1.0 - Math.min(distinct, totalRows) * 1.0 / totalRows;
            score -= Math.min(dupRate * 30.0, 30.0);
        }
        return round2(Math.max(0.0, score));
    }

    /** 判断是否为数值类型（决定是否统计零值） */
    private boolean isNumericType(String dataType) {
        for (String p : NUMERIC_PREFIXES) {
            if (dataType.startsWith(p)) {
                return true;
            }
        }
        return false;
    }

    /** 判断是否为 LOB 大对象类型（CLOB/NCLOB/BLOB/LONG 不支持 DISTINCT 聚合） */
    private boolean isLobType(String dataType) {
        for (String p : LOB_PREFIXES) {
            if (dataType.startsWith(p)) {
                return true;
            }
        }
        return false;
    }

    private long toLong(Object o) {
        if (o == null) return 0L;
        if (o instanceof Number) return ((Number) o).longValue();
        try {
            return Long.parseLong(String.valueOf(o).trim());
        } catch (NumberFormatException e) {
            return 0L;
        }
    }

    private double round2(double v) {
        return Math.round(v * 100.0) / 100.0;
    }
}
