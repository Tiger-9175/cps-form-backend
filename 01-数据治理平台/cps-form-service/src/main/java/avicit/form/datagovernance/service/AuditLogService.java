package avicit.form.datagovernance.service;
import com.baomidou.dynamic.datasource.annotation.DS;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.*;

/**
 * 安全审计日志服务
 * 提供审计日志分页查询、统计概览与导出等业务逻辑
 *
 * <p>审计日志记录所有数据访问操作，支持按操作类型、用户、表名、时间范围筛选，
 * 并为仪表盘提供操作类型分布与每日趋势统计数据。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-25
 */
@Service
@DS("lcqd")
public class AuditLogService {

    private static final Logger log = LoggerFactory.getLogger(AuditLogService.class);

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private GovernanceCalendarService governanceCalendarService;

    /**
     * 分页查询审计日志
     *
     * @param startTime     开始时间 (可为null)
     * @param endTime       结束时间 (可为null)
     * @param operationType 操作类型 (可为null)
     * @param userName      用户名 (可为null)
     * @param tableName     表名 (可为null)
     * @param pageNum       页码
     * @param pageSize      每页条数
     * @return Map 包含 data(日志列表) + total(总记录数)
     */
    public Map<String, Object> getAuditLogs(String startTime, String endTime,
                                             String operationType, String userName,
                                             String tableName, int pageNum, int pageSize) {
        Map<String, Object> result = new HashMap<>();
        StringBuilder whereClause = new StringBuilder(" WHERE 1=1");
        List<Object> params = new ArrayList<>();

        if (startTime != null && !startTime.isEmpty()) {
            whereClause.append(" AND OPERATION_TIME >= TO_TIMESTAMP(?, 'YYYY-MM-DD HH24:MI:SS')");
            params.add(startTime);
        }
        if (endTime != null && !endTime.isEmpty()) {
            whereClause.append(" AND OPERATION_TIME <= TO_TIMESTAMP(?, 'YYYY-MM-DD HH24:MI:SS')");
            params.add(endTime);
        }
        if (operationType != null && !operationType.isEmpty()) {
            whereClause.append(" AND OPERATION_TYPE = ?");
            params.add(operationType);
        }
        if (userName != null && !userName.isEmpty()) {
            whereClause.append(" AND USER_NAME LIKE ?");
            params.add("%" + userName + "%");
        }
        if (tableName != null && !tableName.isEmpty()) {
            whereClause.append(" AND TABLE_NAME LIKE ?");
            params.add("%" + tableName + "%");
        }

        String countSql = "SELECT COUNT(*) FROM DATA_ACCESS_AUDIT_LOG" + whereClause;
        Integer total = jdbcTemplate.queryForObject(countSql, Integer.class, params.toArray());

        int offset = (pageNum - 1) * pageSize;
        String dataSql = "SELECT "
                + "ID AS \"id\", "
                + "OPERATION_TYPE AS \"operationType\", "
                + "USER_NAME AS \"userName\", "
                + "TABLE_NAME AS \"tableName\", "
                + "TARGET_TABLE AS \"targetTable\", "
                + "DETAIL AS \"detail\", "
                + "OPERATION_TIME AS \"operationTime\", "
                + "IP_ADDRESS AS \"ipAddress\", "
                + "SUCCESS AS \"success\", "
                + "RESULT AS \"result\" "
                + "FROM DATA_ACCESS_AUDIT_LOG" + whereClause
                + " ORDER BY OPERATION_TIME DESC OFFSET ? ROWS FETCH NEXT ? ROWS ONLY";
        List<Object> dataParams = new ArrayList<>(params);
        dataParams.add(offset);
        dataParams.add(pageSize);
        List<Map<String, Object>> list = jdbcTemplate.queryForList(dataSql, dataParams.toArray());

        result.put("data", list);
        result.put("total", total);
        log.debug("审计日志查询完成, pageNum={}, pageSize={}, total={}", pageNum, pageSize, total);
        return result;
    }

    /**
     * 获取审计统计概览（操作类型分布 + 近N天每日趋势）
     *
     * @param days 统计天数
     * @return Map 包含 typeDistribution + dailyTrend
     */
    public Map<String, Object> getAuditStats(int days) {
        Map<String, Object> result = new HashMap<>();
        int negDays = -Math.abs(days);

        // 今日操作数
        String todaySql = "SELECT COUNT(*) FROM DATA_ACCESS_AUDIT_LOG WHERE TRUNC(OPERATION_TIME) = TRUNC(SYSDATE)";
        Integer todayCount = jdbcTemplate.queryForObject(todaySql, Integer.class);

        // 查询操作数
        String querySql = "SELECT COUNT(*) FROM DATA_ACCESS_AUDIT_LOG WHERE OPERATION_TYPE = 'QUERY'";
        Integer queryCount = jdbcTemplate.queryForObject(querySql, Integer.class);

        // 修改操作数
        String updateSql = "SELECT COUNT(*) FROM DATA_ACCESS_AUDIT_LOG WHERE OPERATION_TYPE IN ('UPDATE', 'INSERT', 'DELETE')";
        Integer updateCount = jdbcTemplate.queryForObject(updateSql, Integer.class);

        // 异常操作数（SUCCESS=0 或 RESULT 非 SUCCESS）
        String anomalySql = "SELECT COUNT(*) FROM DATA_ACCESS_AUDIT_LOG WHERE SUCCESS = 0 OR RESULT != 'SUCCESS'";
        Integer anomalyCount = jdbcTemplate.queryForObject(anomalySql, Integer.class);

        // 操作类型分布 (近N天)
        String typeSql = "SELECT OPERATION_TYPE AS eventType, COUNT(*) AS count "
                + "FROM DATA_ACCESS_AUDIT_LOG "
                + "WHERE OPERATION_TIME >= SYSDATE + ? "
                + "GROUP BY OPERATION_TYPE ORDER BY count DESC";
        List<Map<String, Object>> typeDistribution = jdbcTemplate.queryForList(typeSql, negDays);

        // 每日趋势（近N天）
        String trendSql = "SELECT TRUNC(OPERATION_TIME) AS logDate, COUNT(*) AS count "
                + "FROM DATA_ACCESS_AUDIT_LOG "
                + "WHERE OPERATION_TIME >= SYSDATE + ? "
                + "GROUP BY TRUNC(OPERATION_TIME) ORDER BY logDate";
        List<Map<String, Object>> dailyTrend = jdbcTemplate.queryForList(trendSql, negDays);

        result.put("todayCount", todayCount != null ? todayCount : 0);
        result.put("queryCount", queryCount != null ? queryCount : 0);
        result.put("updateCount", updateCount != null ? updateCount : 0);
        result.put("anomalyCount", anomalyCount != null ? anomalyCount : 0);
        result.put("typeDistribution", typeDistribution);
        result.put("dailyTrend", dailyTrend);
        log.debug("审计统计查询完成, days={}, todayCount={}, 类型分布数={}, 趋势日数={}",
                days, todayCount, typeDistribution.size(), dailyTrend.size());
        return result;
    }

    /**
     * 导出审计日志（返回JSON列表）
     *
     * @param startTime     开始时间 (可为null)
     * @param endTime       结束时间 (可为null)
     * @param operationType 操作类型 (可为null)
     * @param userName      用户名 (可为null)
     * @param tableName     表名 (可为null)
     * @return 审计日志列表
     */
    public List<Map<String, Object>> exportAuditLogs(String startTime, String endTime,
                                                      String operationType, String userName,
                                                      String tableName) {
        StringBuilder whereClause = new StringBuilder(" WHERE 1=1");
        List<Object> params = new ArrayList<>();

        if (startTime != null && !startTime.isEmpty()) {
            whereClause.append(" AND OPERATION_TIME >= TO_TIMESTAMP(?, 'YYYY-MM-DD HH24:MI:SS')");
            params.add(startTime);
        }
        if (endTime != null && !endTime.isEmpty()) {
            whereClause.append(" AND OPERATION_TIME <= TO_TIMESTAMP(?, 'YYYY-MM-DD HH24:MI:SS')");
            params.add(endTime);
        }
        if (operationType != null && !operationType.isEmpty()) {
            whereClause.append(" AND OPERATION_TYPE = ?");
            params.add(operationType);
        }
        if (userName != null && !userName.isEmpty()) {
            whereClause.append(" AND USER_NAME LIKE ?");
            params.add("%" + userName + "%");
        }
        if (tableName != null && !tableName.isEmpty()) {
            whereClause.append(" AND TABLE_NAME LIKE ?");
            params.add("%" + tableName + "%");
        }

        String sql = "SELECT ID, OPERATION_TYPE, USER_NAME, TABLE_NAME, TARGET_TABLE, DETAIL, "
                + "TO_CHAR(OPERATION_TIME, 'YYYY-MM-DD HH24:MI:SS') AS OPERATION_TIME, "
                + "IP_ADDRESS, SUCCESS, RESULT "
                + "FROM DATA_ACCESS_AUDIT_LOG" + whereClause
                + " ORDER BY OPERATION_TIME DESC";
        List<Map<String, Object>> list = jdbcTemplate.queryForList(sql, params.toArray());
        log.info("审计日志导出完成, 共 {} 条记录", list.size());
        return list;
    }

    /**
     * 写入审计日志
     *
     * <p>由 AOP 切面 {@code AuditLogAspect} 在拦截到 {@code @AuditLog} 注解的方法后调用，
     * 记录操作类型、用户、表名、IP、成功/失败及描述等信息到 DATA_ACCESS_AUDIT_LOG 表。</p>
     *
     * @param operationType 操作类型 (QUERY/INSERT/UPDATE/DELETE/EXPORT 等)
     * @param userName      操作用户名
     * @param tableName     操作涉及的表名（同时写入 TABLE_NAME 与 TARGET_TABLE）
     * @param ipAddress     客户端 IP 地址
     * @param success       是否成功
     * @param result        执行结果描述 (SUCCESS/FAIL/DENIED 等)
     * @param detail        操作详情
     */
    public void writeLog(String operationType, String userName, String tableName,
                         String ipAddress, boolean success, String result, String detail) {
        String sql = "INSERT INTO DATA_ACCESS_AUDIT_LOG (ID, OPERATION_TYPE, USER_NAME, TABLE_NAME, TARGET_TABLE, "
                + "OPERATION_TIME, IP_ADDRESS, SUCCESS, RESULT, DETAIL, CREATE_TIME) "
                + "VALUES (SEQ_DATA_ACCESS_AUDIT_LOG.NEXTVAL, ?, ?, ?, ?, SYSDATE, ?, ?, ?, ?, SYSDATE)";
        // DETAIL 列上限 500 字节（UTF-8），超长按字节截断避免 ORA-12899
        String detailVal = truncateUtf8(detail, 500);
        try {
            jdbcTemplate.update(sql, operationType,
                    userName != null ? userName : "SYSTEM",
                    tableName != null ? tableName : "",
                    tableName != null ? tableName : "",
                    ipAddress != null ? ipAddress : "-",
                    success ? 1 : 0,
                    result != null ? result : (success ? "SUCCESS" : "FAIL"),
                    detailVal != null ? detailVal : "");
            log.debug("审计日志写入成功, operationType={}, userName={}, tableName={}, success={}",
                    operationType, userName, tableName, success);
        } catch (Exception e) {
            // 审计日志写入失败不应影响主业务流程
            log.error("写入审计日志失败: operationType={}, userName={}, tableName={}, error={}",
                    operationType, userName, tableName, e.getMessage(), e);
        }
    }

    /** 按 UTF-8 字节数截断字符串（避免切断多字节字符），用于审计 DETAIL 等有长度上限的列 */
    private String truncateUtf8(String s, int maxBytes) {
        if (s == null) return null;
        byte[] bytes = s.getBytes(java.nio.charset.StandardCharsets.UTF_8);
        if (bytes.length <= maxBytes) return s;
        int end = 0, total = 0;
        while (end < bytes.length) {
            int len;
            byte b = bytes[end];
            if ((b & 0x80) == 0) len = 1;
            else if ((b & 0xE0) == 0xC0) len = 2;
            else if ((b & 0xF0) == 0xE0) len = 3;
            else len = 4;
            if (total + len > maxBytes) break;
            total += len;
            end += len;
        }
        return new String(bytes, 0, end, java.nio.charset.StandardCharsets.UTF_8);
    }

    // ================================================================
    // 日志备份与清理
    // ================================================================

    /** 备份文件输出目录，可通过配置 audit.backup.dir 覆盖 */
    @Value("${audit.backup.dir:./backup/audit}")
    private String backupDir;

    /**
     * 备份并清理过期审计日志
     *
     * <p>先按时间范围将待清理的日志导出为 CSV 文件保存到磁盘，
     * 导出成功后再批量删除数据库中的记录，确保数据不丢失。</p>
     *
     * @param beforeDate 清理此日期之前的日志（格式：YYYY-MM-DD）
     * @param backupFileName 备份文件名（不含路径），为 null 时自动生成
     * @return Map 包含 backupPath(备份文件路径) + deletedCount(删除数量) + exportedCount(导出数量)
     */
    public Map<String, Object> backupAndCleanup(String beforeDate, String backupFileName) {
        Map<String, Object> result = new HashMap<>();
        long startTime = System.currentTimeMillis();
        SimpleDateFormat sdf = new SimpleDateFormat("yyyyMMdd_HHmmss");

        // 1. 查询待清理的日志数据
        String querySql = "SELECT ID, OPERATION_TYPE, USER_NAME, TABLE_NAME, TARGET_TABLE, DETAIL, "
                + "TO_CHAR(OPERATION_TIME, 'YYYY-MM-DD HH24:MI:SS') AS OPERATION_TIME, "
                + "IP_ADDRESS, SUCCESS, RESULT, TO_CHAR(CREATE_TIME, 'YYYY-MM-DD HH24:MI:SS') AS CREATE_TIME "
                + "FROM DATA_ACCESS_AUDIT_LOG WHERE OPERATION_TIME < TO_DATE(?, 'YYYY-MM-DD')";
        List<Map<String, Object>> toClean = jdbcTemplate.queryForList(querySql, beforeDate);

        if (toClean.isEmpty()) {
            result.put("backupPath", null);
            result.put("exportedCount", 0);
            result.put("deletedCount", 0);
            result.put("message", "没有需要清理的过期日志（" + beforeDate + " 之前）");
            log.info("日志清理: 未找到 {} 之前的过期日志", beforeDate);
            return result;
        }

        // 2. 创建备份目录
        File dir = new File(backupDir);
        if (!dir.exists() && !dir.mkdirs()) {
            throw new RuntimeException("无法创建备份目录: " + backupDir);
        }

        // 3. 生成备份文件名
        if (backupFileName == null || backupFileName.isEmpty()) {
            backupFileName = "audit_log_backup_" + sdf.format(new Date()) + ".csv";
        }
        if (!backupFileName.endsWith(".csv")) {
            backupFileName += ".csv";
        }
        File backupFile = new File(dir, backupFileName);

        // 4. 导出为 CSV（含 BOM 头确保 Excel 正确识别中文）
        try (FileWriter fw = new FileWriter(backupFile)) {
            fw.write('\uFEFF'); // UTF-8 BOM
            fw.write("ID,操作类型,用户名,表名,目标表,详情,操作时间,IP地址,是否成功,结果,创建时间\n");
            for (Map<String, Object> row : toClean) {
                fw.write(String.join(",",
                        csvEscape(row.get("ID")),
                        csvEscape(row.get("OPERATION_TYPE")),
                        csvEscape(row.get("USER_NAME")),
                        csvEscape(row.get("TABLE_NAME")),
                        csvEscape(row.get("TARGET_TABLE")),
                        csvEscape(row.get("DETAIL")),
                        csvEscape(row.get("OPERATION_TIME")),
                        csvEscape(row.get("IP_ADDRESS")),
                        csvEscape(row.get("SUCCESS")),
                        csvEscape(row.get("RESULT")),
                        csvEscape(row.get("CREATE_TIME"))
                ) + "\n");
            }
            fw.flush();
        } catch (IOException e) {
            throw new RuntimeException("备份文件写入失败: " + backupFile.getAbsolutePath(), e);
        }
        log.info("日志备份完成, 文件: {}, 导出 {} 条记录", backupFile.getAbsolutePath(), toClean.size());

        // 5. 备份成功后删除数据库记录（分批删除，避免长事务）
        String deleteSql = "DELETE FROM DATA_ACCESS_AUDIT_LOG WHERE OPERATION_TIME < TO_DATE(?, 'YYYY-MM-DD') AND ROWNUM <= 5000";
        int totalDeleted = 0;
        int batchCount;
        do {
            batchCount = jdbcTemplate.update(deleteSql, beforeDate);
            totalDeleted += batchCount;
        } while (batchCount >= 5000);

        long elapsed = System.currentTimeMillis() - startTime;
        result.put("backupPath", backupFile.getAbsolutePath());
        result.put("exportedCount", toClean.size());
        result.put("deletedCount", totalDeleted);
        result.put("elapsedMs", elapsed);
        result.put("message", String.format("已备份 %d 条日志至 %s，已删除 %d 条数据库记录，耗时 %d ms",
                toClean.size(), backupFile.getName(), totalDeleted, elapsed));
        log.info("日志清理完成: 备份 {} 条, 删除 {} 条, 耗时 {} ms", toClean.size(), totalDeleted, elapsed);

        // 自动同步治理日历事件
        try {
            String desc = String.format("清理 %s 之前的审计日志，备份 %d 条至 %s，删除 %d 条数据库记录，耗时 %d ms",
                    beforeDate, toClean.size(), backupFile.getName(), totalDeleted, elapsed);
            governanceCalendarService.syncEvent(
                    GovernanceCalendarService.ET_CLEANUP,
                    "审计日志清理 - " + beforeDate + " 之前",
                    desc,
                    new Date(),
                    null,
                    "SYSTEM",
                    GovernanceCalendarService.ST_COMPLETED,
                    "DATA_ACCESS_AUDIT_LOG",
                    GovernanceCalendarService.SM_OPERATION,
                    System.currentTimeMillis());
        } catch (Exception ex) {
            log.warn("审计日志清理后同步治理日历失败: {}", ex.getMessage());
        }

        return result;
    }

    /**
     * CSV 字段转义：包含逗号、引号或换行的字段用双引号包裹
     */
    private String csvEscape(Object value) {
        if (value == null) return "";
        String s = value.toString();
        if (s.contains(",") || s.contains("\"") || s.contains("\n")) {
            return "\"" + s.replace("\"", "\"\"") + "\"";
        }
        return s;
    }

    /**
     * 获取清理统计（指定日期前的日志数量，用于预览）
     *
     * @param beforeDate 截止日期（格式：YYYY-MM-DD）
     * @return 待清理的记录数
     */
    public int countLogsBefore(String beforeDate) {
        String sql = "SELECT COUNT(*) FROM DATA_ACCESS_AUDIT_LOG WHERE OPERATION_TIME < TO_DATE(?, 'YYYY-MM-DD')";
        Integer count = jdbcTemplate.queryForObject(sql, Integer.class, beforeDate);
        return count != null ? count : 0;
    }
}
