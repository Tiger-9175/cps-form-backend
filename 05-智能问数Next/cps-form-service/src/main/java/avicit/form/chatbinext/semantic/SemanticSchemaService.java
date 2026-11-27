package avicit.form.chatbinext.semantic;

import com.baomidou.dynamic.datasource.annotation.DS;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** 只读物理元数据探测；只允许配置的 schema，不拼接用户输入。 */
@Service("chatBiNextSemanticSchemaService")
@DS("lcqd")
public class SemanticSchemaService {

    private final JdbcTemplate jdbcTemplate;

    @Value("${chatbi-next.schema:LCQD}")
    private String defaultSchema;

    public SemanticSchemaService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<Map<String, Object>> tables(String keyword) {
        String schema = safeSchema(defaultSchema);
        String like = "%" + (keyword == null ? "" : keyword.trim().toUpperCase(Locale.ROOT)) + "%";
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                "SELECT TABLE_NAME, NVL(NUM_ROWS, 0) AS ROW_COUNT "
                        + "FROM ALL_TABLES WHERE OWNER = ? AND TABLE_NAME LIKE ? "
                        + "ORDER BY TABLE_NAME",
                schema, like);
        List<Map<String, Object>> out = new ArrayList<>();
        for (Map<String, Object> row : rows) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("schema", schema);
            item.put("table", row.get("TABLE_NAME"));
            item.put("rowCount", row.get("ROW_COUNT"));
            out.add(item);
        }
        return out;
    }

    public List<Map<String, Object>> columns(String schema, String table) {
        String owner = safeSchema(schema == null || schema.trim().isEmpty() ? defaultSchema : schema);
        String tableName = safeIdentifier(table);
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                "SELECT c.COLUMN_NAME, c.DATA_TYPE, c.DATA_LENGTH, c.NULLABLE, "
                        + "       NVL(cc.COMMENTS, '') AS COMMENTS "
                        + "  FROM ALL_TAB_COLUMNS c "
                        + "  LEFT JOIN ALL_COL_COMMENTS cc "
                        + "    ON cc.OWNER = c.OWNER AND cc.TABLE_NAME = c.TABLE_NAME "
                        + "   AND cc.COLUMN_NAME = c.COLUMN_NAME "
                        + " WHERE c.OWNER = ? AND c.TABLE_NAME = ? "
                        + " ORDER BY c.COLUMN_ID",
                owner, tableName);
        List<Map<String, Object>> out = new ArrayList<>();
        for (Map<String, Object> row : rows) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("name", row.get("COLUMN_NAME"));
            item.put("type", row.get("DATA_TYPE"));
            item.put("length", row.get("DATA_LENGTH"));
            item.put("nullable", "Y".equalsIgnoreCase(String.valueOf(row.get("NULLABLE"))));
            item.put("comment", row.get("COMMENTS"));
            item.put("suggestedRole", suggestRole(String.valueOf(row.get("COLUMN_NAME")),
                    String.valueOf(row.get("DATA_TYPE"))));
            out.add(item);
        }
        return out;
    }

    /** 用真实 JOIN 数据推断关系基数；空表返回 UNKNOWN。 */
    public String actualCardinality(String schema, String leftTable, String leftColumn,
                                    String rightTable, String rightColumn) {
        String owner = safeSchema(schema == null || schema.trim().isEmpty() ? defaultSchema : schema);
        String left = safeIdentifier(leftTable);
        String right = safeIdentifier(rightTable);
        String leftCol = safeIdentifier(leftColumn);
        String rightCol = safeIdentifier(rightColumn);
        try {
            Map<String, Object> row = jdbcTemplate.queryForMap(
                    "SELECT COUNT(*) AS TOTAL, "
                            + "COUNT(DISTINCT l." + leftCol + ") AS LEFT_DISTINCT, "
                            + "COUNT(DISTINCT r." + rightCol + ") AS RIGHT_DISTINCT "
                            + "FROM " + owner + "." + left + " l "
                            + "JOIN " + owner + "." + right + " r "
                            + "ON l." + leftCol + " = r." + rightCol);
            long total = number(row.get("TOTAL"));
            long leftDistinct = number(row.get("LEFT_DISTINCT"));
            long rightDistinct = number(row.get("RIGHT_DISTINCT"));
            if (total == 0) {
                return "UNKNOWN";
            }
            if (leftDistinct == total && rightDistinct == total) {
                return "ONE_TO_ONE";
            }
            if (leftDistinct == total) {
                return "ONE_TO_MANY";
            }
            if (rightDistinct == total) {
                return "MANY_TO_ONE";
            }
            return "MANY_TO_MANY";
        } catch (Exception e) {
            return "UNKNOWN";
        }
    }

    private long number(Object value) {
        return value instanceof Number ? ((Number) value).longValue() : 0L;
    }

    public boolean tableExists(String schema, String table) {
        try {
            Integer count = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM ALL_TABLES WHERE OWNER = ? AND TABLE_NAME = ?",
                    Integer.class, safeSchema(schema), safeIdentifier(table));
            return count != null && count > 0;
        } catch (Exception e) {
            return false;
        }
    }

    public boolean columnExists(String schema, String table, String column) {
        try {
            Integer count = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM ALL_TAB_COLUMNS "
                            + "WHERE OWNER = ? AND TABLE_NAME = ? AND COLUMN_NAME = ?",
                    Integer.class, safeSchema(schema), safeIdentifier(table), safeIdentifier(column));
            return count != null && count > 0;
        } catch (Exception e) {
            return false;
        }
    }

    private String suggestRole(String column, String type) {
        String name = column == null ? "" : column.toUpperCase(Locale.ROOT);
        String dataType = type == null ? "" : type.toUpperCase(Locale.ROOT);
        if ("ID".equals(name) || name.endsWith("_ID")) {
            return "ID".equals(name) ? "ID" : "FOREIGN_KEY";
        }
        if (name.contains("TIME") || name.contains("DATE") || dataType.contains("DATE")
                || dataType.contains("TIMESTAMP")) {
            return "TIME";
        }
        if (name.endsWith("_NAME") || "NAME".equals(name)) {
            return "NAME";
        }
        if (dataType.contains("NUMBER") || dataType.contains("DECIMAL")
                || dataType.contains("FLOAT")) {
            return "MEASURE";
        }
        return "DIMENSION";
    }

    private String safeSchema(String schema) {
        String value = schema == null ? defaultSchema : schema.trim().toUpperCase(Locale.ROOT);
        if (!value.matches("[A-Z0-9_$#]+")) {
            throw new IllegalArgumentException("非法 schema");
        }
        return value;
    }

    private String safeIdentifier(String value) {
        if (value == null || !value.trim().toUpperCase(Locale.ROOT).matches("[A-Z0-9_$#]+")) {
            throw new IllegalArgumentException("非法表名/字段名");
        }
        return value.trim().toUpperCase(Locale.ROOT);
    }
}
