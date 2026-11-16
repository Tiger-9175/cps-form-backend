package avicit.form.dataqa.engine;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/** 行过滤：eq/neq/gt/gte/lt/lte/contains/in/between/is_null。 */
public final class FilterOperator implements Operator {

    @Override
    public String name() {
        return "filter";
    }

    @Override
    public ValidationResult validate(PlanStep step, DataTable input) {
        String column = step.string("column");
        if (input.indexOf(column) < 0) {
            return ValidationResult.fail("过滤列不存在: " + column);
        }
        String op = op(step);
        if (!"is_null".equals(op) && !"not_null".equals(op)
                && step.param("value") == null && !"in".equals(op)) {
            return ValidationResult.fail("过滤值不能为空");
        }
        return ValidationResult.ok();
    }

    @Override
    public DataTable apply(PlanStep step, DataTable input) {
        int ci = input.indexOf(step.string("column"));
        String op = op(step);
        Object expected = step.param("value");
        List<List<Object>> out = new ArrayList<>();
        for (List<Object> row : input.getRows()) {
            Object actual = ci < row.size() ? row.get(ci) : null;
            if (matches(actual, op, expected)) {
                out.add(row);
            }
        }
        return input.withRows(out);
    }

    private String op(PlanStep step) {
        String op = step.string("operator");
        return op == null ? "eq" : op.toLowerCase();
    }

    private boolean matches(Object actual, String op, Object expected) {
        switch (op) {
            case "is_null":
                return actual == null || String.valueOf(actual).trim().isEmpty();
            case "not_null":
                return actual != null && !String.valueOf(actual).trim().isEmpty();
            case "eq":
                return EngineValues.equalsValue(actual, expected);
            case "neq":
                return !EngineValues.equalsValue(actual, expected);
            case "contains":
                return EngineValues.str(actual).contains(EngineValues.str(expected));
            case "gt":
                return EngineValues.compare(actual, expected) > 0;
            case "gte":
                return EngineValues.compare(actual, expected) >= 0;
            case "lt":
                return EngineValues.compare(actual, expected) < 0;
            case "lte":
                return EngineValues.compare(actual, expected) <= 0;
            case "in":
                Collection<?> values = expected instanceof Collection
                        ? (Collection<?>) expected : EngineValues.strings(expected);
                for (Object v : values) {
                    if (EngineValues.equalsValue(actual, v)) {
                        return true;
                    }
                }
                return false;
            case "between":
                List<String> range = EngineValues.strings(expected);
                return range.size() >= 2
                        && EngineValues.compare(actual, range.get(0)) >= 0
                        && EngineValues.compare(actual, range.get(1)) <= 0;
            default:
                return false;
        }
    }
}
