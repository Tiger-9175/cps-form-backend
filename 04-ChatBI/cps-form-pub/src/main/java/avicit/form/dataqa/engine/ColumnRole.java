package avicit.form.dataqa.engine;

/**
 * 列角色：让引擎按语义工作，而不是按“姓名/工号/责任人”等业务列名硬编码。
 * 数据集登记时配置；未配置则为 UNKNOWN，走类型推断。
 */
public enum ColumnRole {
    DIMENSION,
    MEASURE,
    TIME,
    ID,
    NAME,
    ORG,
    OTHER,
    UNKNOWN
}
