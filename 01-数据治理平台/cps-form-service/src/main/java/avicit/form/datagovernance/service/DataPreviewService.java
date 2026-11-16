package avicit.form.datagovernance.service;
import com.baomidou.dynamic.datasource.annotation.DS;

import avicit.form.datagovernance.dao.BusinessMetaDao;
import avicit.form.datagovernance.entity.ColumnBusinessMeta;
import avicit.form.datagovernance.entity.OracleColumnInfo;
import avicit.form.datagovernance.entity.TableBusinessInfo;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 数据预览服务
 *
 * <p>功能描述：</p>
 * <ul>
 *   <li>表数据预览（分页查询）</li>
 *   <li>表字段列表查询（含业务元数据）</li>
 *   <li>表详情信息查询</li>
 * </ul>
 *
 * @author 系统生成
 * @since 2026-07-04
 */
@Service
@DS("lcqd")
public class DataPreviewService {

    private static final Logger log = LoggerFactory.getLogger(DataPreviewService.class);

    /** 最大预览行数限制 */
    @Value("${datagov.preview.max-rows:1000}")
    private int maxRows;

    @Autowired
    private BusinessMetaDao businessMetaDao;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private DataMaskService dataMaskService;

    /**
     * 获取表数据预览（分页）
     *
     * <p>使用Oracle的ROWNUM方式实现分页查询，限制最大返回1000行。</p>
     *
     * @param tableName 表名
     * @param tablespace 表空间名（可选，用于表存在性校验）
     * @param pageNum 页码，从1开始
     * @param pageSize 每页大小，最大1000
     * @return 分页结果，包含list、total、pageNum、pageSize
     */
    public Map<String, Object> getTableDataPreview(String tableName, String tablespace, int pageNum, int pageSize) {
        log.info("数据预览，表名: {}, 表空间: {}, 页码: {}, 每页大小: {}", tableName, tablespace, pageNum, pageSize);

        // 校验表名合法性
        validateTableName(tableName, tablespace);

        // 参数修正
        if (pageSize > maxRows) {
            pageSize = maxRows;
        }
        if (pageSize <= 0) {
            pageSize = 20;
        }
        if (pageNum <= 0) {
            pageNum = 1;
        }

        int offset = (pageNum - 1) * pageSize;

        // 查询总记录数
        String countSql = "SELECT COUNT(*) FROM " + tableName;
        int total = jdbcTemplate.queryForObject(countSql, Integer.class);

        // 使用ROWNUM分页查询数据
        String dataSql = "SELECT * FROM (SELECT t.*, ROWNUM rn FROM " + tableName + " t WHERE ROWNUM <= ?) WHERE rn > ?";
        List<Map<String, Object>> dataList = jdbcTemplate.queryForList(dataSql, offset + pageSize, offset);

        // 根据脱敏策略对预览数据执行脱敏（列分级信息来自分类扫描结果）
        dataMaskService.applyMasking(dataList, tableName);

        Map<String, Object> result = new HashMap<>();
        result.put("list", dataList);
        result.put("total", total);
        result.put("pageNum", pageNum);
        result.put("pageSize", pageSize);

        log.info("数据预览完成，总记录数: {}, 当前页记录数: {}", total, dataList.size());
        return result;
    }

    /**
     * 获取字段列表及业务元数据
     *
     * <p>查询表的物理字段信息，并合并对应的业务元数据。</p>
     *
     * @param tableName 表名
     * @param tablespace 表空间名（可选，null则查询所有业务表空间）
     * @return 字段列表（含业务元数据）
     */
    public List<Map<String, Object>> getColumnsWithMeta(String tableName, String tablespace) {
        log.info("查询字段列表+业务元数据，表名: {}, 表空间: {}", tableName, tablespace);

        validateTableName(tableName, tablespace);

        // 接收实体（类型安全），合并为 Map 视图返回
        List<OracleColumnInfo> columnEntities = businessMetaDao.getTableColumns(tableName, tablespace);
        List<ColumnBusinessMeta> metaEntities = businessMetaDao.getColumnBusinessMeta(tableName);

        // 构建业务元数据索引
        Map<String, ColumnBusinessMeta> metaByCol = new HashMap<>();
        for (ColumnBusinessMeta m : metaEntities) {
            if (m.getColumnName() != null) {
                metaByCol.put(m.getColumnName().toUpperCase(), m);
            }
        }

        // 合并字段信息和业务元数据
        List<Map<String, Object>> result = new ArrayList<>();
        for (OracleColumnInfo col : columnEntities) {
            Map<String, Object> cm = new HashMap<>();
            cm.put("columnName", col.getColumnName());
            cm.put("dataType", col.getDataType());
            cm.put("dataLength", col.getDataLength());
            cm.put("dataPrecision", col.getDataPrecision());
            cm.put("dataScale", col.getDataScale());
            cm.put("nullable", col.getNullable());
            cm.put("comments", col.getComments());

            ColumnBusinessMeta meta = col.getColumnName() != null
                    ? metaByCol.get(col.getColumnName().toUpperCase()) : null;
            if (meta != null) {
                cm.put("businessName", meta.getBusinessName());
                cm.put("businessDesc", meta.getBusinessDesc());
                // V5.0：兼容输出 sensitiveLevel（已废弃），同时输出 GB/T 43697 标准字段
                cm.put("sensitiveLevel", meta.getSensitiveLevel());
                cm.put("dataDomain", meta.getDataDomain());
                cm.put("securityCategory", meta.getSecurityCategory());
                cm.put("securityLevel", meta.getSecurityLevel());
            }
            result.add(cm);
        }

        log.info("查询字段列表完成，字段数: {}", result.size());
        return result;
    }

    /**
     * 获取表详情信息
     *
     * <p>包含表的业务元数据和所有字段列表（含业务元数据）。</p>
     *
     * @param tableName 表名
     * @param tablespace 表空间名（可选，null则查询所有业务表空间）
     * @return 表详情，包含tableMeta和columns
     */
    public Map<String, Object> getTableDetail(String tableName, String tablespace) {
        log.info("查询表详情，表名: {}, 表空间: {}", tableName, tablespace);

        validateTableName(tableName, tablespace);

        // 查询表业务元数据（类型安全）
        TableBusinessInfo tableInfo = businessMetaDao.getTableBusinessMeta(tableName);
        Map<String, Object> result = new HashMap<>();
        if (tableInfo != null) {
            result.put("tableName", tableInfo.getTableName());
            result.put("businessName", tableInfo.getBusinessName());
            result.put("businessDesc", tableInfo.getBusinessDesc());
            result.put("dataOwner", tableInfo.getDataOwner());
            result.put("domainName", tableInfo.getDomainName());
            result.put("domainDesc", tableInfo.getDomainDesc());
        } else {
            result.put("tableName", tableName);
        }

        // 查询字段列表（含业务元数据）
        result.put("columns", getColumnsWithMeta(tableName, tablespace));

        log.info("查询表详情完成，表名: {}, 字段数: {}", tableName, ((List<?>) result.get("columns")).size());
        return result;
    }

    /**
     * 校验表名合法性
     *
     * <p>校验规则：</p>
     * <ul>
     *   <li>表名不能为空</li>
     *   <li>表必须存在于数据库的业务表空间中</li>
     *   <li>表名必须符合命名规范（字母开头，字母数字下划线组成）</li>
     * </ul>
     *
     * @param tableName 待校验的表名
     * @param tablespace 表空间名（可选，null则检查所有业务表空间）
     * @throws IllegalArgumentException 如果表名不合法
     */
    private void validateTableName(String tableName, String tablespace) {
        if (tableName == null || tableName.trim().isEmpty()) {
            throw new IllegalArgumentException("表名不能为空");
        }

        boolean exists = businessMetaDao.checkTableExists(tableName, tablespace);
        if (!exists) {
            throw new IllegalArgumentException("表不存在: " + tableName);
        }

        if (!tableName.matches("^[A-Za-z][A-Za-z0-9_]*$")) {
            throw new IllegalArgumentException("表名不合法: " + tableName);
        }
    }

    // ========== Controller 兼容方法 ==========

    /**
     * 获取TablePreview。
     *
     * @param tableName String
     * @param pageNum int
     * @param pageSize int
     *
     * @return List<Map<String, Object>> 结果列表
     */
    public List<Map<String, Object>> getTablePreview(String tableName, int pageNum, int pageSize) {
        List<Map<String, Object>> all = getColumnsWithMeta(tableName, null);
        int start = (pageNum - 1) * pageSize;
        int end = Math.min(start + pageSize, all.size());
        if (start >= all.size()) return new ArrayList<>();
        return all.subList(start, end);
    }

    /**
     * 统计TableRows数量。
     *
     * @param tableName String
     *
     * @return int 影响行数或计数
     */
    public int countTableRows(String tableName) {
        try {
            String safeTable = sanitizeTableName(tableName);
            Long count = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM " + safeTable, Long.class);
            return count != null ? count.intValue() : 0;
        } catch (Exception e) {
            log.warn("统计表 {} 行数失败：{}", tableName, e.getMessage());
            return 0;
        }
    }

    public List<Map<String, Object>> getTableSchema(String tableName) {
        return getColumnsWithMeta(tableName, null);
    }

    /**
     * 业务方法：executeQuery。
     *
     * @param sql String
     *
     * @return List<Map<String, Object>> 结果列表
     */
    public List<Map<String, Object>> executeQuery(String sql) {
        try {
            String upper = sql.trim().toUpperCase();
            if (!upper.startsWith("SELECT")) {
                throw new IllegalArgumentException("仅支持 SELECT 语句");
            }
            if (!upper.contains("ROWNUM") && !upper.contains("LIMIT")) {
                sql = "SELECT * FROM (" + sql + ") WHERE ROWNUM <= 1000";
            }
            return jdbcTemplate.queryForList(sql);
        } catch (Exception e) {
            log.error("执行自定义 SQL 失败：{}", e.getMessage(), e);
            return new ArrayList<>();
        }
    }

    /**
     * 表名注入防护：仅允许字母、数字、下划线。
     */
    private String sanitizeTableName(String tableName) {
        if (tableName == null || !tableName.matches("^[a-zA-Z0-9_]+$")) {
            throw new IllegalArgumentException("非法表名：" + tableName);
        }
        return tableName;
    }
}
