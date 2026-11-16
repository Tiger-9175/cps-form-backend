package avicit.form.dataqa.engine;

/** 通用列类型；不绑定任何业务指标。 */
public enum ColumnType {
    STRING,
    NUMBER,
    DATE,
    BOOLEAN,
    UNKNOWN;

    public static ColumnType infer(Object value) {
        if (value == null) {
            return UNKNOWN;
        }
        if (value instanceof Number) {
            return NUMBER;
        }
        if (value instanceof Boolean) {
            return BOOLEAN;
        }
        if (value instanceof java.util.Date) {
            return DATE;
        }
        String s = String.valueOf(value).trim();
        if (s.matches("-?\\d+(\\.\\d+)?")) {
            return NUMBER;
        }
        if (s.matches("\\d{4}[-/]\\d{1,2}([-/]\\d{1,2})?.*")) {
            return DATE;
        }
        return STRING;
    }
}
