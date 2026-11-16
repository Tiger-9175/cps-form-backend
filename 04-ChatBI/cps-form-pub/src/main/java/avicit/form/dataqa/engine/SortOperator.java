package avicit.form.dataqa.engine;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** 排序：数值按数值比较，文本按字符串比较，空值置后。 */
public final class SortOperator implements Operator {

    @Override
    public String name() {
        return "sort";
    }

    @Override
    public ValidationResult validate(PlanStep step, DataTable input) {
        if (input.indexOf(step.string("column")) < 0) {
            return ValidationResult.fail("排序列不存在: " + step.string("column"));
        }
        return ValidationResult.ok();
    }

    @Override
    public DataTable apply(PlanStep step, DataTable input) {
        int ci = input.indexOf(step.string("column"));
        boolean desc = step.bool("desc", false);
        List<List<Object>> rows = new ArrayList<>(input.getRows());
        Comparator<List<Object>> comparator = (a, b) -> {
            Object av = ci < a.size() ? a.get(ci) : null;
            Object bv = ci < b.size() ? b.get(ci) : null;
            if (av == null && bv == null) {
                return 0;
            }
            if (av == null) {
                return 1;
            }
            if (bv == null) {
                return -1;
            }
            return EngineValues.compare(av, bv);
        };
        rows.sort(desc ? comparator.reversed() : comparator);
        return input.withRows(rows);
    }
}
