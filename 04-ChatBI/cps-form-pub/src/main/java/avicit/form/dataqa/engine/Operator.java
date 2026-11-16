package avicit.form.dataqa.engine;

/** 通用算子：所有执行都是确定的，不直接调用大模型。 */
public interface Operator {

    String name();

    ValidationResult validate(PlanStep step, DataTable input);

    DataTable apply(PlanStep step, DataTable input);
}
