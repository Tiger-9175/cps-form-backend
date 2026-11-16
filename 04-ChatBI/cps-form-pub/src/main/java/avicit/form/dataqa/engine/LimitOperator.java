package avicit.form.dataqa.engine;

import java.util.ArrayList;
import java.util.List;

/** 限制行数。 */
public final class LimitOperator implements Operator {

    @Override
    public String name() {
        return "limit";
    }

    @Override
    public ValidationResult validate(PlanStep step, DataTable input) {
        int n = step.intValue("limit", step.intValue("n", -1));
        return n < 0 ? ValidationResult.fail("limit 必须是非负整数") : ValidationResult.ok();
    }

    @Override
    public DataTable apply(PlanStep step, DataTable input) {
        int n = step.intValue("limit", step.intValue("n", 100));
        List<List<Object>> rows = input.getRows();
        if (n >= rows.size()) {
            return input;
        }
        return input.withRows(new ArrayList<>(rows.subList(0, Math.max(n, 0))));
    }
}
