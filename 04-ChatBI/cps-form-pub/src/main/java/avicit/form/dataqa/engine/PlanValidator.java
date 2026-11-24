package avicit.form.dataqa.engine;

import java.util.ArrayList;
import java.util.List;

/**
 * QueryPlan 校验/试运行：逐步骤校验并执行，提前发现算子、列、参数和类型问题。
 */
public final class PlanValidator {

    private final OperatorRegistry registry;
    private final int maxRows;

    public PlanValidator() {
        this(OperatorRegistry.defaults(), 10000);
    }

    public PlanValidator(OperatorRegistry registry, int maxRows) {
        this.registry = registry == null ? OperatorRegistry.defaults() : registry;
        this.maxRows = maxRows <= 0 ? 10000 : maxRows;
    }

    public ValidationResult validate(QueryPlan plan, DataTable input) {
        DryRun result = dryRun(plan, input, false);
        return result.isValid()
                ? ValidationResult.ok()
                : ValidationResult.fail(result.getErrors().toArray(new String[0]));
    }

    public DryRun dryRun(QueryPlan plan, DataTable input) {
        return dryRun(plan, input, true);
    }

    private DryRun dryRun(QueryPlan plan, DataTable input, boolean keepRows) {
        long start = System.currentTimeMillis();
        List<String> errors = new ArrayList<>();
        if (plan == null) {
            errors.add("查询计划不能为空");
            return DryRun.fail(errors, start);
        }
        if (input == null) {
            errors.add("输入数据表不能为空");
            return DryRun.fail(errors, start);
        }
        DataTable current = input;
        List<PlanStep> steps = plan.getSteps();
        for (int i = 0; i < steps.size(); i++) {
            PlanStep step = steps.get(i);
            Operator operator = registry.get(step.getOp());
            if (operator == null) {
                errors.add("第" + (i + 1) + "步：不支持的算子 " + step.getOp());
                break;
            }
            ValidationResult validation = operator.validate(step, current);
            if (!validation.isValid()) {
                errors.add("第" + (i + 1) + "步[" + step.getOp() + "]："
                        + validation.message());
                break;
            }
            try {
                current = operator.apply(step, current);
            } catch (RuntimeException e) {
                errors.add("第" + (i + 1) + "步[" + step.getOp() + "]执行失败："
                        + (e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage()));
                break;
            }
            if (current == null) {
                errors.add("第" + (i + 1) + "步[" + step.getOp() + "]返回空结果");
                break;
            }
            if (current.size() > maxRows) {
                current = current.withRows(current.getRows().subList(0, maxRows));
            }
        }
        if (!errors.isEmpty()) {
            return DryRun.fail(errors, start);
        }
        return new DryRun(true, new ArrayList<>(), current.getColumns(),
                keepRows ? current.getRows() : new ArrayList<>(),
                current.size(), System.currentTimeMillis() - start);
    }

    /** dry-run 结果。 */
    public static final class DryRun {
        private final boolean valid;
        private final List<String> errors;
        private final List<ColumnMeta> columns;
        private final List<List<Object>> rows;
        private final int rowCount;
        private final long elapsedMs;

        private DryRun(boolean valid, List<String> errors, List<ColumnMeta> columns,
                       List<List<Object>> rows, int rowCount, long elapsedMs) {
            this.valid = valid;
            this.errors = errors;
            this.columns = columns == null ? new ArrayList<>() : columns;
            this.rows = rows == null ? new ArrayList<>() : rows;
            this.rowCount = rowCount;
            this.elapsedMs = elapsedMs;
        }

        private static DryRun fail(List<String> errors, long start) {
            return new DryRun(false, errors, new ArrayList<>(), new ArrayList<>(),
                    0, System.currentTimeMillis() - start);
        }

        public boolean isValid() { return valid; }
        public List<String> getErrors() { return errors; }
        public List<ColumnMeta> getColumns() { return columns; }
        public List<List<Object>> getRows() { return rows; }
        public int getRowCount() { return rowCount; }
        public long getElapsedMs() { return elapsedMs; }
    }
}
