package avicit.form.dataqa.engine;

/** 分组别名：v0.1 直接复用聚合算子，未填聚合时默认输出行数。 */
public final class GroupOperator implements Operator {

    private final AggregateOperator delegate = new AggregateOperator();

    @Override
    public String name() {
        return "group";
    }

    @Override
    public ValidationResult validate(PlanStep step, DataTable input) {
        return delegate.validate(step, input);
    }

    @Override
    public DataTable apply(PlanStep step, DataTable input) {
        return delegate.apply(step, input);
    }
}
