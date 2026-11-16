package avicit.form.datagovernance.service;
import com.baomidou.dynamic.datasource.annotation.DS;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 安全风险服务
 * 提供安全风险概览、趋势分析与详情查询等业务逻辑
 *
 * <p>数据来源为 DATA_SECURITY_RISK 表（若表不存在或为空则返回模拟数据），
 * 供安全风险仪表盘使用。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-25
 */
@Service
@DS("lcqd")
public class SecurityRiskService {

    private static final Logger log = LoggerFactory.getLogger(SecurityRiskService.class);

    @Autowired
    private JdbcTemplate jdbcTemplate;

    /**
     * 获取安全风险概览（高危/中危/低危数量 + 风险分布）
     *
     * @return Map 包含 highRisk, mediumRisk, lowRisk, riskList
     */
    public Map<String, Object> getRiskOverview() {
        Map<String, Object> result = new HashMap<>();

        // 按风险等级统计（排除已解决）
        String countSql = "SELECT RISK_LEVEL, COUNT(*) AS cnt FROM DATA_SECURITY_RISK "
                + "WHERE STATUS != 'RESOLVED' GROUP BY RISK_LEVEL";
        List<Map<String, Object>> countList = querySafe(countSql);
        int highRisk = 0;
        int mediumRisk = 0;
        int lowRisk = 0;
        for (Map<String, Object> row : countList) {
            String level = String.valueOf(row.get("RISK_LEVEL")).toUpperCase();
            int cnt = Integer.parseInt(String.valueOf(row.get("CNT")));
            switch (level) {
                case "HIGH": highRisk = cnt; break;
                case "MEDIUM": mediumRisk = cnt; break;
                case "LOW": lowRisk = cnt; break;
                default: break;
            }
        }

        // 风险列表（TOP 20，排除已解决）- 使用双引号别名返回 camelCase 字段名以匹配前端
        String listSql = "SELECT ID AS \"id\", TITLE AS \"title\", DESCRIPTION AS \"description\", "
                + "RISK_TYPE AS \"riskType\", RISK_LEVEL AS \"riskLevel\", "
                + "TABLE_NAME AS \"tableName\", COLUMN_NAME AS \"columnName\", "
                + "SOURCE AS \"source\", SUGGESTION AS \"suggestion\", "
                + "STATUS AS \"status\", HANDLER AS \"handler\", "
                + "TO_CHAR(DETECTED_AT, 'YYYY-MM-DD HH24:MI:SS') AS \"discoveredTime\", "
                + "RESOLVED AS \"resolved\", "
                + "TO_CHAR(RESOLVED_AT, 'YYYY-MM-DD HH24:MI:SS') AS \"resolvedAt\" "
                + "FROM DATA_SECURITY_RISK WHERE STATUS != 'RESOLVED' "
                + "ORDER BY CASE RISK_LEVEL WHEN 'HIGH' THEN 1 WHEN 'MEDIUM' THEN 2 WHEN 'LOW' THEN 3 ELSE 4 END, "
                + "DETECTED_AT DESC OFFSET 0 ROWS FETCH NEXT 20 ROWS ONLY";
        List<Map<String, Object>> riskList = querySafe(listSql);

        // 如果数据库无数据，返回模拟数据
        if (riskList.isEmpty() && highRisk == 0 && mediumRisk == 0 && lowRisk == 0) {
            log.info("DATA_SECURITY_RISK 表为空或不存在，返回模拟风险数据");
            return buildMockOverview();
        }

        result.put("highRisk", highRisk);
        result.put("mediumRisk", mediumRisk);
        result.put("lowRisk", lowRisk);
        result.put("riskList", riskList);
        return result;
    }

    /**
     * 获取风险趋势数据
     *
     * @param months 统计月数
     * @return 按月聚合的风险趋势列表
     */
    public List<Map<String, Object>> getRiskTrend(int months) {
        String sql = "SELECT TO_CHAR(DETECTED_AT, 'YYYY-MM') AS month, "
                + "RISK_LEVEL, COUNT(*) AS count "
                + "FROM DATA_SECURITY_RISK "
                + "WHERE DETECTED_AT >= ADD_MONTHS(SYSDATE, -?) "
                + "GROUP BY TO_CHAR(DETECTED_AT, 'YYYY-MM'), RISK_LEVEL "
                + "ORDER BY month, RISK_LEVEL";
        List<Map<String, Object>> trend = querySafe(sql, months);

        if (trend.isEmpty()) {
            log.info("DATA_SECURITY_RISK 趋势数据为空，返回模拟趋势");
            return buildMockTrend(months);
        }
        return trend;
    }

    /**
     * 获取指定风险项的详情
     *
     * @param id 风险记录ID
     * @return 风险详情Map，若不存在则返回null
     */
    public Map<String, Object> getRiskDetail(Long id) {
        String sql = "SELECT ID AS \"id\", TITLE AS \"title\", DESCRIPTION AS \"description\", "
                + "RISK_TYPE AS \"riskType\", RISK_LEVEL AS \"riskLevel\", "
                + "TABLE_NAME AS \"tableName\", COLUMN_NAME AS \"columnName\", "
                + "SOURCE AS \"source\", SUGGESTION AS \"suggestion\", "
                + "STATUS AS \"status\", HANDLER AS \"handler\", "
                + "TO_CHAR(DETECTED_AT, 'YYYY-MM-DD HH24:MI:SS') AS \"discoveredTime\", "
                + "RESOLVED AS \"resolved\", "
                + "TO_CHAR(RESOLVED_AT, 'YYYY-MM-DD HH24:MI:SS') AS \"resolvedAt\" "
                + "FROM DATA_SECURITY_RISK WHERE ID = ?";
        List<Map<String, Object>> list = querySafe(sql, id);
        if (list.isEmpty()) {
            log.warn("风险详情查询: ID={} 不存在", id);
            return null;
        }
        return list.get(0);
    }

    /**
     * 处理风险：将状态更新为 IN_PROGRESS，并设置处理人
     *
     * @param id      风险记录ID
     * @param handler 处理人
     * @return 是否更新成功
     */
    public boolean handleRisk(Long id, String handler) {
        String sql = "UPDATE DATA_SECURITY_RISK SET STATUS = 'IN_PROGRESS', HANDLER = ?, "
                + "UPDATE_TIME = SYSDATE WHERE ID = ?";
        try {
            int rows = jdbcTemplate.update(sql, handler, id);
            if (rows > 0) {
                log.info("风险 ID={} 已开始处理，处理人={}", id, handler);
            }
            return rows > 0;
        } catch (Exception e) {
            log.warn("处理风险失败: ID={}, error={}", id, e.getMessage());
            return false;
        }
    }

    /**
     * 解决风险：将状态更新为 RESOLVED，设置 RESOLVED=1 和 RESOLVED_AT
     *
     * @param id      风险记录ID
     * @param handler 处理人
     * @return 是否更新成功
     */
    public boolean resolveRisk(Long id, String handler) {
        String sql = "UPDATE DATA_SECURITY_RISK SET STATUS = 'RESOLVED', HANDLER = ?, "
                + "RESOLVED = 1, RESOLVED_AT = SYSDATE, UPDATE_TIME = SYSDATE WHERE ID = ?";
        try {
            int rows = jdbcTemplate.update(sql, handler, id);
            if (rows > 0) {
                log.info("风险 ID={} 已解决，处理人={}", id, handler);
            }
            return rows > 0;
        } catch (Exception e) {
            log.warn("解决风险失败: ID={}, error={}", id, e.getMessage());
            return false;
        }
    }

    /**
     * 从分类扫描结果同步风险
     * 查询 CONFIRM_STATUS='PENDING' 且 MATCHED_GRADE 为高等级（SECRET/CONFIDENTIAL/TOP_SECRET）的记录，
     * 自动生成 CLASSIFICATION 类型风险写入 DATA_SECURITY_RISK
     *
     * @return 新生成的风险数量
     */
    public int syncRisksFromScan() {
        String querySql = "SELECT TABLE_NAME, COLUMN_NAME, MATCHED_GRADE, MATCH_REASON "
                + "FROM DG_CLASSIFICATION_SCAN_RESULT "
                + "WHERE CONFIRM_STATUS = 'PENDING' "
                + "AND MATCHED_GRADE IN ('SECRET', 'CONFIDENTIAL', 'TOP_SECRET')";

        List<Map<String, Object>> scanResults = querySafe(querySql);
        if (scanResults.isEmpty()) {
            log.info("没有待处理的高等级分类扫描结果，无需同步");
            return 0;
        }

        String insertSql = "INSERT INTO DATA_SECURITY_RISK (ID, TITLE, DESCRIPTION, RISK_TYPE, RISK_LEVEL, "
                + "TABLE_NAME, COLUMN_NAME, SOURCE, SUGGESTION, STATUS, HANDLER, DETECTED_AT, RESOLVED) "
                + "VALUES (SEQ_DATA_SECURITY_RISK.NEXTVAL, ?, ?, 'CLASSIFICATION', ?, ?, ?, 'SCAN_LOG', ?, 'OPEN', NULL, SYSDATE, 0)";

        int count = 0;
        for (Map<String, Object> row : scanResults) {
            String tableName = String.valueOf(row.get("TABLE_NAME"));
            String columnName = row.get("COLUMN_NAME") != null ? String.valueOf(row.get("COLUMN_NAME")) : "";
            String matchedGrade = String.valueOf(row.get("MATCHED_GRADE"));

            String title = tableName + (columnName.isEmpty() ? "" : "." + columnName) + " 字段未分级";
            String description = tableName + (columnName.isEmpty() ? "" : "." + columnName)
                    + " 字段扫描匹配到 " + matchedGrade + " 级别，但未确认分级";
            // SECRET/CONFIDENTIAL/TOP_SECRET 均视为高危
            String riskLevel = "HIGH";
            String suggestion = generateSuggestion("CLASSIFICATION", tableName, columnName);

            try {
                jdbcTemplate.update(insertSql, title, description, riskLevel, tableName, columnName, suggestion);
                count++;
            } catch (Exception e) {
                log.warn("同步风险失败: {}.{}", tableName, columnName, e);
            }
        }
        log.info("从扫描结果同步风险完成，共生成 {} 条风险", count);
        return count;
    }

    /**
     * 根据风险类型动态生成修复建议
     *
     * @param riskType   风险类型
     * @param tableName  关联表名
     * @param columnName 关联列名
     * @return 修复建议文本
     */
    public String generateSuggestion(String riskType, String tableName, String columnName) {
        String qualified = columnName != null && !columnName.isEmpty()
                ? tableName + "." + columnName
                : tableName;
        switch (riskType) {
            case "CLASSIFICATION":
                return "跳转到分类扫描管理，将" + qualified + "字段分级为\"秘密\"";
            case "MASK_POLICY":
                return "跳转到脱敏策略管理，为" + qualified + "字段配置掩码策略";
            case "PERMISSION":
                return "立即回收相关用户权限，审计近7天" + tableName + "表访问记录";
            case "DATA_LEAK":
                return "冻结相关账号，追溯" + tableName + "表导出数据流向";
            case "AUDIT_GAP":
                return "在审计配置中开启" + tableName + "表的DML审计";
            default:
                return "请排查风险并采取相应措施";
        }
    }

    // ==================== 辅助方法 ====================

    /**
     * 安全查询，表不存在时返回空列表而不抛异常
     */
    private List<Map<String, Object>> querySafe(String sql, Object... params) {
        try {
            return jdbcTemplate.queryForList(sql, params);
        } catch (Exception e) {
            log.warn("安全风险查询失败（表可能不存在）: {}", e.getMessage());
            return new ArrayList<>();
        }
    }

    /**
     * 计算 N 小前的时间字符串，格式 yyyy-MM-dd HH:mm:ss
     * 与前端 mock/data.js 的 ago(h) 保持一致
     */
    private String hoursAgo(int hours) {
        return java.time.LocalDateTime.now()
                .minusHours(hours)
                .format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
    }

    /**
     * 构建模拟风险概览数据
     * 数据与前端 mock/data.js 中的 riskList（20 条）保持一致
     */
    private Map<String, Object> buildMockOverview() {
        Map<String, Object> result = new HashMap<>();

        List<Map<String, Object>> riskList = new ArrayList<>();
        riskList.add(buildRiskItem(1L, "非授权用户尝试访问发动机遥测数据", "非授权用户尝试访问发动机遥测数据",
                "HIGH", "PERMISSION", "ENGINE_TELEMETRY", "", "ACCESS_LOG",
                "立即回收相关用户权限，审计近7天访问记录", "OPEN", "", hoursAgo(2), false, null));
        riskList.add(buildRiskItem(2L, "成本中心数据被批量导出", "成本中心数据被批量导出，疑似数据泄露",
                "HIGH", "DATA_LEAK", "COST_CENTER", "", "AUDIT_LOG",
                "冻结相关账号，追溯导出数据流向", "IN_PROGRESS", "李明辉", hoursAgo(6), false, null));
        riskList.add(buildRiskItem(3L, "航点坐标字段未分级", "航点坐标字段未分级，涉及国防安全",
                "HIGH", "CLASSIFICATION", "FLIGHT_ROUTE", "WAYPOINT_LAT", "SCAN_LOG",
                "立即将WAYPOINT_LAT/LON字段分级为\"秘密\"", "OPEN", "", hoursAgo(10), false, null));
        riskList.add(buildRiskItem(4L, "身份证号字段未配置脱敏策略", "身份证号字段未配置脱敏策略",
                "MEDIUM", "MASK_POLICY", "STAFF_CERTIFICATION", "ID_CARD", "SCAN_LOG",
                "为ID_CARD字段配置部分掩码策略", "OPEN", "", hoursAgo(12), false, null));
        riskList.add(buildRiskItem(5L, "检测到权限异常提升行为", "检测到权限异常提升行为",
                "MEDIUM", "PERMISSION", "STAFF_CERTIFICATION", "", "PRIVILEGE_LOG",
                "已回滚权限变更", "RESOLVED", "王海峰", hoursAgo(24), true, hoursAgo(20)));
        riskList.add(buildRiskItem(6L, "该表未开启操作审计", "该表未开启操作审计，存在合规风险",
                "MEDIUM", "AUDIT_GAP", "PILOT_TRAINING", "", "COMPLIANCE_LOG",
                "在审计配置中开启该表的DML审计", "IN_PROGRESS", "陈丽华", hoursAgo(36), false, null));
        riskList.add(buildRiskItem(7L, "非工作时间大量查询飞行记录数据", "非工作时间大量查询飞行记录数据",
                "MEDIUM", "DATA_LEAK", "FLIGHT_RECORD", "", "QUERY_LOG",
                "设置非工作时间查询阈值告警", "OPEN", "", hoursAgo(48), false, null));
        riskList.add(buildRiskItem(8L, "故障描述字段分级过低", "故障描述字段分级过低，应升级为机密",
                "MEDIUM", "CLASSIFICATION", "MAINTENANCE_LOG", "FAULT_DESC", "SCAN_LOG",
                "将FAULT_DESC字段从\"内部\"升级为\"机密\"", "OPEN", "", hoursAgo(60), false, null));
        riskList.add(buildRiskItem(9L, "航班时刻表脱敏策略未启用", "航班时刻表脱敏策略未启用",
                "LOW", "MASK_POLICY", "FLIGHT_SCHEDULE", "", "SCAN_LOG",
                "已评估，公开数据无需脱敏", "IGNORED", "刘志远", hoursAgo(72), false, null));
        riskList.add(buildRiskItem(10L, "航电日志查询操作未记录审计", "航电日志查询操作未记录审计",
                "LOW", "AUDIT_GAP", "AVIONICS_LOG", "", "COMPLIANCE_LOG",
                "开启QUERY操作审计", "OPEN", "", hoursAgo(96), false, null));
        riskList.add(buildRiskItem(11L, "培训计划表权限设置过宽", "培训计划表权限设置过宽",
                "LOW", "PERMISSION", "TRAINING_PLAN", "", "PRIVILEGE_LOG",
                "已收紧查询权限到相关部门", "RESOLVED", "张建国", hoursAgo(120), true, hoursAgo(100)));
        riskList.add(buildRiskItem(12L, "培训资料表缺少分类目录", "培训资料表缺少分类目录",
                "LOW", "CLASSIFICATION", "TRAINING_MATERIAL", "", "SCAN_LOG",
                "归类到\"人力资源\"分类目录下", "OPEN", "", hoursAgo(144), false, null));
        riskList.add(buildRiskItem(13L, "联系电话字段脱敏规则不规范", "联系电话字段脱敏规则不规范",
                "LOW", "MASK_POLICY", "CONTACT_INFO", "PHONE", "SCAN_LOG",
                "使用标准手机号脱敏规则（前3后4）", "IN_PROGRESS", "陈丽华", hoursAgo(168), false, null));
        riskList.add(buildRiskItem(14L, "医疗记录表存在未授权访问痕迹", "医疗记录表存在未授权访问痕迹",
                "HIGH", "DATA_LEAK", "MEDICAL_RECORD", "", "ACCESS_LOG",
                "已修复权限漏洞并完成审计追溯", "RESOLVED", "王海峰", hoursAgo(192), true, hoursAgo(180)));
        riskList.add(buildRiskItem(15L, "DML操作审计日志保留期不足90天", "DML操作审计日志保留期不足90天",
                "MEDIUM", "AUDIT_GAP", "ENGINE_TELEMETRY", "", "COMPLIANCE_LOG",
                "调整日志保留策略为180天", "OPEN", "", hoursAgo(216), false, null));
        riskList.add(buildRiskItem(16L, "质量检验表存在越权修改记录", "质量检验表存在越权修改记录",
                "MEDIUM", "PERMISSION", "QUALITY_INSPECTION", "", "PRIVILEGE_LOG",
                "回收修改权限，规范审批流程", "IN_PROGRESS", "李明辉", hoursAgo(240), false, null));
        riskList.add(buildRiskItem(17L, "机场信息表分级标识缺失", "机场信息表分级标识缺失",
                "LOW", "CLASSIFICATION", "AIRPORT_INFO", "", "SCAN_LOG",
                "标记为\"公开\"分级", "OPEN", "", hoursAgo(264), false, null));
        riskList.add(buildRiskItem(18L, "薪资记录表全掩码策略过于严格", "薪资记录表全掩码策略过于严格",
                "MEDIUM", "MASK_POLICY", "SALARY_RECORD", "", "SCAN_LOG",
                "改为部分掩码，保留汇总字段可读", "OPEN", "", hoursAgo(288), false, null));
        riskList.add(buildRiskItem(19L, "航班统计报表存在异常导出", "航班统计报表存在异常导出",
                "LOW", "DATA_LEAK", "FLIGHT_STATISTICS", "", "AUDIT_LOG",
                "已确认正常业务导出", "RESOLVED", "张建国", hoursAgo(312), true, hoursAgo(300)));
        riskList.add(buildRiskItem(20L, "库存表无操作审计", "库存表无操作审计",
                "LOW", "AUDIT_GAP", "WAREHOUSE_INVENTORY", "", "COMPLIANCE_LOG",
                "已评估，低敏感数据暂不开启审计", "IGNORED", "刘志远", hoursAgo(336), false, null));

        // 按等级统计
        int highRisk = 0, mediumRisk = 0, lowRisk = 0;
        for (Map<String, Object> item : riskList) {
            String level = String.valueOf(item.get("riskLevel"));
            switch (level) {
                case "HIGH": highRisk++; break;
                case "MEDIUM": mediumRisk++; break;
                case "LOW": lowRisk++; break;
                default: break;
            }
        }

        result.put("highRisk", highRisk);
        result.put("mediumRisk", mediumRisk);
        result.put("lowRisk", lowRisk);
        result.put("riskList", riskList);
        return result;
    }

    /**
     * 构建模拟风险趋势数据
     */
    private List<Map<String, Object>> buildMockTrend(int months) {
        List<Map<String, Object>> trend = new ArrayList<>();
        int[][] mockData = {
                {2, 5, 12}, {1, 6, 13}, {3, 7, 14}, {2, 8, 15}, {3, 8, 15}, {3, 8, 15}
        };
        String[] levels = {"HIGH", "MEDIUM", "LOW"};
        java.time.LocalDate now = java.time.LocalDate.now();
        int start = Math.min(months, mockData.length);
        for (int i = 0; i < start; i++) {
            String month = now.minusMonths(start - 1 - i).format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM"));
            for (int j = 0; j < levels.length; j++) {
                Map<String, Object> item = new HashMap<>();
                item.put("MONTH", month);
                item.put("RISK_LEVEL", levels[j]);
                item.put("COUNT", mockData[i][j]);
                trend.add(item);
            }
        }
        return trend;
    }

    /**
     * 构建单个风险项Map
     * 字段名使用 camelCase，与前端 mock/data.js 保持一致
     */
    private Map<String, Object> buildRiskItem(Long id, String title, String description,
                                               String riskLevel, String riskType, String tableName,
                                               String columnName, String source, String suggestion,
                                               String status, String handler, String detectedAt,
                                               Boolean resolved, String resolvedAt) {
        Map<String, Object> item = new HashMap<>();
        item.put("id", id);
        item.put("title", title);
        item.put("description", description);
        item.put("riskLevel", riskLevel);
        item.put("riskType", riskType);
        item.put("tableName", tableName);
        item.put("columnName", columnName);
        item.put("source", source);
        item.put("suggestion", suggestion);
        item.put("status", status);
        item.put("handler", handler);
        item.put("discoveredTime", detectedAt);
        item.put("resolved", resolved ? 1 : 0);
        item.put("resolvedAt", resolvedAt);
        return item;
    }
}
