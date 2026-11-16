package avicit.form.datagovernance.service;
import com.baomidou.dynamic.datasource.annotation.DS;

import avicit.form.datagovernance.common.base.BaseServiceImpl;
import avicit.form.datagovernance.dao.QualityAlertMapper;
import avicit.form.datagovernance.entity.QualityAlert;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 质量预警 Service 实现
 *
 * <p>继承 {@link BaseServiceImpl}，自动获得通用 CRUD 实现。
 * 另保留质量预警原有的列表查询、详情查看、统计分布、确认预警等业务逻辑。</p>
 *
 * <p>数据来源为 DG_QUALITY_ALERT 表（V3.9.0 起替换原内存 Mock），
 * 与 ALERT_RULE 通过 RULE_ID 关联，可由预警引擎 AlertRuleEngineService 写入。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-28
 */
@Service
@DS("lcqd")
public class QualityAlertServiceImpl
        extends BaseServiceImpl<QualityAlertMapper, QualityAlert>
        implements IQualityAlertService {

    private static final Logger log = LoggerFactory.getLogger(QualityAlertServiceImpl.class);

    @Autowired
    private JdbcTemplate jdbcTemplate;

    /**
     * 分页获取质量预警列表
     *
     * @param type     预警类型（可选）
     * @param severity 严重程度（可选）
     * @param pageNum  页码
     * @param pageSize 每页大小
     * @return 包含 total、list 的分页结果
     */
    @Override
    public Map<String, Object> listAlerts(String type, String severity, int pageNum, int pageSize) {
        log.info("查询质量预警列表: type={}, severity={}, pageNum={}, pageSize={}", type, severity, pageNum, pageSize);

        StringBuilder where = new StringBuilder(" WHERE 1=1");
        List<Object> args = new ArrayList<>();
        if (type != null && !type.isEmpty()) {
            where.append(" AND ALERT_TYPE = ?");
            args.add(type);
        }
        if (severity != null && !severity.isEmpty()) {
            where.append(" AND SEVERITY = ?");
            args.add(severity);
        }

        // 总数
        String countSql = "SELECT COUNT(*) FROM DG_QUALITY_ALERT" + where;
        Integer total = queryForInt(countSql, args.toArray());

        // 分页列表
        int start = (pageNum - 1) * pageSize;
        String listSql = "SELECT ID AS \"id\", RULE_ID AS \"ruleId\", ALERT_TYPE AS \"type\", "
                + "SEVERITY AS \"severity\", TABLE_NAME AS \"tableName\", COLUMN_NAME AS \"columnName\", "
                + "TITLE AS \"title\", DESCRIPTION AS \"description\", "
                + "DETECTED_VALUE AS \"detectedValue\", THRESHOLD AS \"threshold\", "
                + "ACKNOWLEDGED AS \"acknowledged\", ACKNOWLEDGED_BY AS \"acknowledgedBy\", "
                + "TO_CHAR(ACKNOWLEDGED_AT, 'YYYY-MM-DD HH24:MI:SS') AS \"acknowledgedAt\", "
                + "TO_CHAR(CREATED_AT, 'YYYY-MM-DD HH24:MI:SS') AS \"createdAt\", "
                + "TO_CHAR(UPDATED_AT, 'YYYY-MM-DD HH24:MI:SS') AS \"updatedAt\" "
                + "FROM DG_QUALITY_ALERT" + where
                + " ORDER BY CREATED_AT DESC OFFSET ? ROWS FETCH NEXT ? ROWS ONLY";
        List<Object> listArgs = new ArrayList<>(args);
        listArgs.add(start);
        listArgs.add(pageSize);
        List<Map<String, Object>> list = querySafe(listSql, listArgs.toArray());

        // 转换 acknowledged 字段为 Integer（兼容前端）
        for (Map<String, Object> row : list) {
            Object ack = row.get("acknowledged");
            if (ack != null) {
                row.put("acknowledged", toInt(ack));
            }
        }

        Map<String, Object> result = new HashMap<>();
        result.put("total", total);
        result.put("list", list);
        result.put("pageNum", pageNum);
        result.put("pageSize", pageSize);
        return result;
    }

    /**
     * 获取预警详情
     *
     * @param id 预警 ID
     * @return 预警详情，不存在返回 null
     */
    @Override
    public Map<String, Object> getAlertDetail(Long id) {
        log.info("获取预警详情: id={}", id);
        String sql = "SELECT ID AS \"id\", RULE_ID AS \"ruleId\", ALERT_TYPE AS \"type\", "
                + "SEVERITY AS \"severity\", TABLE_NAME AS \"tableName\", COLUMN_NAME AS \"columnName\", "
                + "TITLE AS \"title\", DESCRIPTION AS \"description\", "
                + "DETECTED_VALUE AS \"detectedValue\", THRESHOLD AS \"threshold\", "
                + "ACKNOWLEDGED AS \"acknowledged\", ACKNOWLEDGED_BY AS \"acknowledgedBy\", "
                + "TO_CHAR(ACKNOWLEDGED_AT, 'YYYY-MM-DD HH24:MI:SS') AS \"acknowledgedAt\", "
                + "TO_CHAR(CREATED_AT, 'YYYY-MM-DD HH24:MI:SS') AS \"createdAt\", "
                + "TO_CHAR(UPDATED_AT, 'YYYY-MM-DD HH24:MI:SS') AS \"updatedAt\" "
                + "FROM DG_QUALITY_ALERT WHERE ID = ?";
        List<Map<String, Object>> list = querySafe(sql, id);
        if (list.isEmpty()) {
            log.warn("预警详情查询: ID={} 不存在", id);
            return null;
        }
        Map<String, Object> row = list.get(0);
        Object ack = row.get("acknowledged");
        if (ack != null) {
            row.put("acknowledged", toInt(ack));
        }
        return row;
    }

    /**
     * 获取预警统计（按严重度和类型分布）
     *
     * @return 包含 severityDistribution、typeDistribution 的统计数据
     */
    @Override
    public Map<String, Object> getAlertStats() {
        log.info("获取预警统计数据");
        Map<String, Object> result = new HashMap<>();

        // 严重程度分布
        Map<String, Long> severityDist = new HashMap<>();
        severityDist.put("CRITICAL", 0L);
        severityDist.put("HIGH", 0L);
        severityDist.put("MEDIUM", 0L);
        severityDist.put("LOW", 0L);
        List<Map<String, Object>> sevRows = querySafe(
                "SELECT SEVERITY, COUNT(*) AS CNT FROM DG_QUALITY_ALERT GROUP BY SEVERITY");
        for (Map<String, Object> row : sevRows) {
            String sev = String.valueOf(row.get("SEVERITY")).toUpperCase();
            long cnt = toLong(row.get("CNT"));
            severityDist.put(sev, cnt);
        }

        // 类型分布
        Map<String, Long> typeDist = new HashMap<>();
        String[] knownTypes = {"NULL_RATIO", "DUPLICATE", "OUTLIER", "FRESHNESS", "CONSISTENCY",
                "SECURITY", "GOVERNANCE", "PERFORMANCE", "QUALITY"};
        for (String t : knownTypes) {
            typeDist.put(t, 0L);
        }
        List<Map<String, Object>> typeRows = querySafe(
                "SELECT ALERT_TYPE, COUNT(*) AS CNT FROM DG_QUALITY_ALERT GROUP BY ALERT_TYPE");
        for (Map<String, Object> row : typeRows) {
            String typ = String.valueOf(row.get("ALERT_TYPE")).toUpperCase();
            long cnt = toLong(row.get("CNT"));
            typeDist.put(typ, cnt);
        }

        int totalAlerts = queryForInt("SELECT COUNT(*) FROM DG_QUALITY_ALERT");
        int unacknowledged = queryForInt(
                "SELECT COUNT(*) FROM DG_QUALITY_ALERT WHERE ACKNOWLEDGED = 0");

        result.put("severityDistribution", severityDist);
        result.put("typeDistribution", typeDist);
        result.put("totalAlerts", totalAlerts);
        result.put("unacknowledged", unacknowledged);
        return result;
    }

    /**
     * 确认预警
     *
     * @param id       预警 ID
     * @param userName 确认人用户名
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void acknowledgeAlert(Long id, String userName) {
        log.info("确认预警: id={}, userName={}", id, userName);
        String sql = "UPDATE DG_QUALITY_ALERT SET ACKNOWLEDGED = 1, ACKNOWLEDGED_BY = ?, "
                + "ACKNOWLEDGED_AT = SYSDATE, UPDATED_AT = SYSDATE WHERE ID = ?";
        try {
            int rows = jdbcTemplate.update(sql, userName, id);
            if (rows > 0) {
                log.info("预警 ID={} 已确认，确认人={}", id, userName);
            } else {
                log.warn("预警 ID={} 不存在，确认失败", id);
            }
        } catch (Exception e) {
            log.warn("确认预警失败: id={}, error={}", id, e.getMessage());
            throw new RuntimeException("确认预警失败: " + e.getMessage());
        }
    }

    // ==================== 辅助方法 ====================

    private Integer queryForInt(String sql, Object... args) {
        try {
            Integer v = jdbcTemplate.queryForObject(sql, Integer.class, args);
            return v != null ? v : 0;
        } catch (Exception e) {
            log.warn("查询失败（表可能不存在）: sql={}, error={}", sql, e.getMessage());
            return 0;
        }
    }

    private List<Map<String, Object>> querySafe(String sql, Object... args) {
        try {
            return jdbcTemplate.queryForList(sql, args);
        } catch (Exception e) {
            log.warn("查询失败（表可能不存在）: sql={}, error={}", sql, e.getMessage());
            return new ArrayList<>();
        }
    }

    private int toInt(Object o) {
        if (o == null) return 0;
        if (o instanceof Number) return ((Number) o).intValue();
        try { return Integer.parseInt(String.valueOf(o)); } catch (Exception e) { return 0; }
    }

    private long toLong(Object o) {
        if (o == null) return 0L;
        if (o instanceof Number) return ((Number) o).longValue();
        try { return Long.parseLong(String.valueOf(o)); } catch (Exception e) { return 0L; }
    }
}
