package avicit.form.dataqa.engine;

import java.util.ArrayList;
import java.util.List;

/** 派生列：alias = left op right，right 可以是列或数字。 */
public final class DeriveOperator implements Operator {

    @Override
    public String name() {
        return "derive";
    }

    @Override
    public ValidationResult validate(PlanStep step, DataTable input) {
        String alias = step.string("alias");
        if (alias == null || alias.trim().isEmpty()) {
            return ValidationResult.fail("derive.alias 不能为空");
        }
        if (input.indexOf(step.string("left")) < 0 && EngineValues.number(step.param("left")) == null) {
            return ValidationResult.fail("derive.left 不存在: " + step.string("left"));
        }
        Object right = step.param("right");
        if (input.indexOf(String.valueOf(right)) < 0 && EngineValues.number(right) == null) {
            return ValidationResult.fail("derive.right 不存在: " + right);
        }
        return ValidationResult.ok();
    }

    @Override
    public DataTable apply(PlanStep step, DataTable input) {
        String alias = step.string("alias");
        Object left = step.param("left");
        Object right = step.param("right");
        String op = step.string("operator");
        if (op == null) {
            op = step.string("op");
        }
        int li = input.indexOf(String.valueOf(left));
        int ri = input.indexOf(String.valueOf(right));
        List<ColumnMeta> outCols = new ArrayList<>(input.getColumns());
        outCols.add(ColumnMeta.of(alias, ColumnType.NUMBER, ColumnRole.MEASURE));
        List<List<Object>> outRows = new ArrayList<>();
        for (List<Object> row : input.getRows()) {
            Double lv = li >= 0 ? EngineValues.number(li < row.size() ? row.get(li) : null)
                    : EngineValues.number(left);
            Double rv = ri >= 0 ? EngineValues.number(ri < row.size() ? row.get(ri) : null)
                    : EngineValues.number(right);
            Double result = null;
            if (lv != null && rv != null) {
                switch (op == null ? "+" : op) {
                    case "-": result = lv - rv; break;
                    case "*": result = lv * rv; break;
                    case "/": result = Math.abs(rv) < 1e-12 ? null : lv / rv; break;
                    default: result = lv + rv; break;
                }
            }
            List<Object> out = new ArrayList<>(row);
            out.add(result);
            outRows.add(out);
        }
        return input.withColumns(outCols, outRows);
    }
}
