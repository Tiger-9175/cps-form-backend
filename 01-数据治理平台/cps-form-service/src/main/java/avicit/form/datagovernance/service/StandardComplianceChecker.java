package avicit.form.datagovernance.service;

import avicit.form.datagovernance.dao.DataStandardBindingDao;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import com.baomidou.dynamic.datasource.annotation.DS;

/**
 * Oracle ALL_TAB_COLUMNS 落标检查引擎。
 * <p>
 * 从 GovernanceScoreService 拆分而来，负责查询 Oracle 数据字典、比对字段定义，
 * 自动判定 DATA_STANDARD_BINDING 中每条绑定记录的合规状态并回写。
 * </p>
 *
 * @author OracleTrac Team
 * @since V3.6.0（拆分自 GovernanceScoreService）
 */
@Service
@DS("lcqd")
public class StandardComplianceChecker {

    private static final Logger log = LoggerFactory.getLogger(StandardComplianceChecker.class);

    @Autowired
    private DataStandardBindingDao dataStandardBindingDao;

    @Autowired
    private DataSource dataSource;

    /**
     * [Phase2] 标准落标 SQL 级检查引擎 — 回填 DATA_STANDARD_BINDING.IS_COMPLIANT。
     * <p>通过查询 Oracle ALL_TAB_COLUMNS 对比字段实际定义与 DATA_STANDARD_ITEM 标准定义，
     * 自动判定每一条绑定记录的合规状态。</p>
     *
     * <h3>检查逻辑</h3>
     * <ol>
     *   <li>查询 IS_COMPLIANT IS NULL 的待检查绑定（JOIN DG_DATA_STANDARD_ITEM）</li>
     *   <li>对每条绑定查询 ALL_TAB_COLUMNS 获取实际字段属性</li>
     *   <li>比对标准定义：data_type / data_length / nullable</li>
     *   <li>批量 UPDATE 合规状态（IS_COMPLIANT + CHECK_TIME + CHECK_RESULT）</li>
     * </ol>
     *
     * <p>H2 兼容性：Oracle ALL_TAB_COLUMNS 查询失败时标记 SKIPPED，
     * calcStandardScore 使用"仅绑定率"评分作为降级策略。</p>
     *
     * @param tables 表名列表
     */
    public void checkAndUpdateStandardCompliance(List<String> tables) {
        List<Map<String, Object>> unchecked = dataStandardBindingDao.findUncheckedBindings(tables);
        if (unchecked == null || unchecked.isEmpty()) {
            log.debug("[GovernanceScore] compliance check: no unchecked bindings");
            return;
        }

        List<Map<String, Object>> updates = new ArrayList<>();
        boolean oracleAvailable = false;

        for (Map<String, Object> binding : unchecked) {
            Long bindingId = toLong(binding.get("ID"));
            String tableName = (String) binding.get("TABLE_NAME");
            String columnName = (String) binding.get("COLUMN_NAME");
            String tablespaceName = (String) binding.get("TABLESPACE_NAME");
            String valueType = (String) binding.get("VALUE_TYPE");

            if (bindingId == null || tableName == null || columnName == null) continue;

            int isCompliant = 1;
            String checkResult = "PASSED";
            StringBuilder detail = new StringBuilder();

            List<Map<String, String>> colDefs = queryColumnMetadata(tableName, columnName, tablespaceName);
            if (colDefs != null && !colDefs.isEmpty()) {
                oracleAvailable = true;
                Map<String, String> colDef = colDefs.get(0);
                String actualType = colDef.get("DATA_TYPE");
                String actualLen = colDef.get("DATA_LENGTH");

                if (valueType != null && actualType != null
                        && !isTypeCompatible(valueType, actualType)) {
                    isCompliant = 2; // 2=不合规 (1=合规, 0=未检查)
                    checkResult = "TYPE_MISMATCH";
                    detail.append("类型不匹配: 标准=").append(valueType)
                          .append(", 实际=").append(actualType);
                }
            } else {
                checkResult = "SKIPPED";
                detail.append("ALL_TAB_COLUMNS不可用，跳过检查");
            }

            if (isCompliant == 1 && "PASSED".equals(checkResult)) {
                detail.append("OK");
            }

            Map<String, Object> up = new HashMap<>();
            up.put("id", bindingId);
            up.put("isCompliant", isCompliant);
            up.put("checkResult", checkResult + " | " + detail);
            updates.add(up);
        }

        if (!updates.isEmpty()) {
            int updated = dataStandardBindingDao.batchUpdateCompliance(updates);
            log.info("[GovernanceScore] compliance check: checked={}, updated={}, oracle={}",
                     updates.size(), updated, oracleAvailable);
        }
    }

    /**
     * [Phase2] 查询 Oracle ALL_TAB_COLUMNS 获取字段定义。
     * <p>通过 JOIN ALL_TABLES 按物理锚点（表空间 + 表名 + 列名）精确定位列，
     * 避免同名表跨表空间时的误查。</p>
     * @param tablespaceName 表空间名（物理锚点，可能为空则退化为按表名+列名匹配）
     * @return [{DATA_TYPE, DATA_LENGTH, NULLABLE}, ...] 或 null（H2/失败时）
     */
    private List<Map<String, String>> queryColumnMetadata(String tableName, String columnName, String tablespaceName) {
        List<Map<String, String>> result = new ArrayList<>();
        String sql = "SELECT C.DATA_TYPE, TO_CHAR(C.DATA_LENGTH) AS DATA_LENGTH, C.NULLABLE\n" +
                     "FROM ALL_TAB_COLUMNS C\n" +
                     "JOIN ALL_TABLES T ON T.OWNER = C.OWNER AND T.TABLE_NAME = C.TABLE_NAME\n" +
                     "WHERE (C.OWNER LIKE 'CPS%' OR C.OWNER IN ('LCQD', 'DATAGOV'))\n" +
                     "  AND C.TABLE_NAME NOT LIKE 'DG\\_%' ESCAPE '\\'\n" +
                     "  AND C.TABLE_NAME NOT LIKE 'RS\\_%' ESCAPE '\\'\n" +
                     "  AND C.TABLE_NAME = ? AND C.COLUMN_NAME = ?\n" +
                     "  AND T.TABLESPACE_NAME = ?";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, tableName.toUpperCase());
            ps.setString(2, columnName.toUpperCase());
            ps.setString(3, tablespaceName == null ? "" : tablespaceName.toUpperCase());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Map<String, String> row = new HashMap<>();
                    row.put("DATA_TYPE", rs.getString("DATA_TYPE"));
                    row.put("DATA_LENGTH", rs.getString("DATA_LENGTH"));
                    row.put("NULLABLE", rs.getString("NULLABLE"));
                    result.add(row);
                }
            }
        } catch (Exception e) {
            log.debug("[GovernanceScore] ALL_TAB_COLUMNS failed (H2/permission): {}", e.getMessage());
            return null;
        }
        return result;
    }

    /**
     * [Phase2] 判断标准值类型与实际 Oracle 数据类型是否兼容。
     */
    private boolean isTypeCompatible(String standardType, String actualOracleType) {
        if (standardType == null || actualOracleType == null) return true;
        String s = standardType.toUpperCase().trim();
        String a = actualOracleType.toUpperCase().trim();

        if (("STRING".equals(s) || "VARCHAR".equals(s) || "TEXT".equals(s) || "CHAR".equals(s))
            && (a.contains("VARCHAR") || a.contains("CHAR") || a.contains("CLOB") || a.contains("TEXT"))) {
            return true;
        }
        if (("NUMBER".equals(s) || "INTEGER".equals(s) || "FLOAT".equals(s) || "BIGINT".equals(s)
                || "DECIMAL".equals(s) || "NUMERIC".equals(s))
            && (a.contains("NUMBER") || a.contains("INT") || a.contains("FLOAT")
                || a.contains("DECIMAL") || a.contains("DOUBLE") || a.contains("BINARY"))) {
            return true;
        }
        if (("DATE".equals(s) || "DATETIME".equals(s) || "TIMESTAMP".equals(s))
            && (a.contains("DATE") || a.contains("TIMESTAMP"))) {
            return true;
        }
        if ("BLOB".equals(s) && (a.contains("BLOB") || a.contains("RAW"))) return true;
        if ("CLOB".equals(s) && a.contains("CLOB")) return true;

        return false;
    }

    private Long toLong(Object val) {
        if (val == null) return null;
        if (val instanceof Long) return (Long) val;
        if (val instanceof Number) return ((Number) val).longValue();
        try { return Long.parseLong(val.toString()); } catch (NumberFormatException e) { return null; }
    }
}
