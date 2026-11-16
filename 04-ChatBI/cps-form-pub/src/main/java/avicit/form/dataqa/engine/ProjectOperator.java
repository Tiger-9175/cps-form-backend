package avicit.form.dataqa.engine;

import java.util.ArrayList;
import java.util.List;

/** 取列。 */
public final class ProjectOperator implements Operator {

    @Override
    public String name() {
        return "project";
    }

    @Override
    public ValidationResult validate(PlanStep step, DataTable input) {
        List<String> names = EngineValues.strings(step.param("columns"));
        if (names.isEmpty()) {
            return ValidationResult.fail("project.columns 不能为空");
        }
        for (String name : names) {
            if (input.indexOf(name) < 0) {
                return ValidationResult.fail("取列不存在: " + name);
            }
        }
        return ValidationResult.ok();
    }

    @Override
    public DataTable apply(PlanStep step, DataTable input) {
        List<String> names = EngineValues.strings(step.param("columns"));
        List<Integer> indexes = new ArrayList<>();
        List<ColumnMeta> columns = new ArrayList<>();
        for (String name : names) {
            int idx = input.indexOf(name);
            indexes.add(idx);
            columns.add(input.getColumns().get(idx));
        }
        List<List<Object>> rows = new ArrayList<>();
        for (List<Object> row : input.getRows()) {
            List<Object> out = new ArrayList<>();
            for (Integer idx : indexes) {
                out.add(idx < row.size() ? row.get(idx) : null);
            }
            rows.add(out);
        }
        return input.withColumns(columns, rows);
    }
}
