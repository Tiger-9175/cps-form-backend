package avicit.form.dataqa.engine;

/** 顺序执行 QueryPlan；所有算子都必须先校验再执行。 */
public final class PlanExecutor {

    private final OperatorRegistry registry;
    private final int maxRows;

    public PlanExecutor() {
        this(OperatorRegistry.defaults(), 10000);
    }

    public PlanExecutor(OperatorRegistry registry, int maxRows) {
        this.registry = registry == null ? OperatorRegistry.defaults() : registry;
        this.maxRows = maxRows <= 0 ? 10000 : maxRows;
    }

    public DataTable execute(QueryPlan plan, DataTable input) {
        if (plan == null) {
            throw new EngineException("查询计划不能为空");
        }
        if (input == null) {
            throw new EngineException("输入数据表不能为空");
        }
        DataTable current = input;
        for (PlanStep step : plan.getSteps()) {
            Operator operator = registry.get(step.getOp());
            if (operator == null) {
                throw new EngineException("不支持的算子: " + step.getOp());
            }
            ValidationResult validation = operator.validate(step, current);
            if (!validation.isValid()) {
                throw new EngineException("算子[" + step.getOp() + "]校验失败: "
                        + validation.message());
            }
            current = operator.apply(step, current);
            if (current == null) {
                throw new EngineException("算子[" + step.getOp() + "]返回空结果");
            }
            if (current.size() > maxRows) {
                current = current.withRows(current.getRows().subList(0, maxRows));
            }
        }
        return current;
    }
}
