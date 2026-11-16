package avicit.form.resultshare.dto;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * 动态筛选条件（对应 02-架构设计 §3.1.5 的 {@code FieldFilter}）。
 *
 * <p>入参形态示例：{@code {"fieldKey":"field_0006","op":"BETWEEN","values":["2023-01-01","2024-12-31"]}}</p>
 *
 * <h3>安全约定</h3>
 * <p>{@code fieldKey} 必须命中"该分类可筛选字段白名单"并通过
 * {@link avicit.form.resultshare.common.SqlIdentifierValidator}（在 Service 层校验），
 * 值一律以 {@code #{}} 参数绑定，绝不拼接。</p>
 *
 * @author resultshare Team
 * @since 2026-09-23
 */
public class FieldFilter implements Serializable {

    private static final long serialVersionUID = 1L;

    // 操作符常量（对应 §12.3 的字段过滤 op）
    public static final String OP_EQ = "EQ";
    public static final String OP_LIKE = "LIKE";
    public static final String OP_IN = "IN";
    public static final String OP_BETWEEN = "BETWEEN";
    public static final String OP_GT = "GT";
    public static final String OP_LT = "LT";

    /** 字段键（必须命中白名单） */
    private String fieldKey;

    /** 操作符：EQ / LIKE / IN / BETWEEN / GT / LT */
    private String op;

    /** 条件值列表（EQ/LIKE/GT/LT 取第 1 个；IN 取全部；BETWEEN 取前 2 个） */
    private List<String> values = new ArrayList<String>();

    public FieldFilter() {
    }

    public FieldFilter(String fieldKey, String op, List<String> values) {
        this.fieldKey = fieldKey;
        this.op = op;
        this.values = values != null ? values : new ArrayList<String>();
    }

    /** 首个值（EQ/LIKE/GT/LT 用），空集合返回 null */
    public String getFirstValue() {
        return (values == null || values.isEmpty()) ? null : values.get(0);
    }

    /** 第二个值（BETWEEN 上界用），不足 2 个返回 null */
    public String getSecondValue() {
        return (values == null || values.size() < 2) ? null : values.get(1);
    }

    public boolean hasValues() {
        return values != null && !values.isEmpty();
    }

    public String getFieldKey() {
        return fieldKey;
    }

    public void setFieldKey(String fieldKey) {
        this.fieldKey = fieldKey;
    }

    public String getOp() {
        return op;
    }

    public void setOp(String op) {
        this.op = op;
    }

    public List<String> getValues() {
        return values;
    }

    public void setValues(List<String> values) {
        this.values = values;
    }
}
