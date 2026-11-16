package avicit.form.resultshare.dto;

import java.io.Serializable;

/**
 * 字段改类型请求体（PUT /result-field-def/{id}/type，对应 §7.1 #15）。
 *
 * <p>三步走：{@code confirm=false} 先返回影响量（受影响成果数 / 试转换结果）；
 * {@code confirm=true} 才真正落库改类型。</p>
 *
 * @author resultshare Team
 * @since 2026-09-23
 */
public class FieldTypeChangeRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 目标类型码（12 种之一） */
    private String fieldType;

    /** 是否确认执行（false = 仅预检） */
    private Boolean confirm = Boolean.FALSE;

    public String getFieldType() {
        return fieldType;
    }

    public void setFieldType(String fieldType) {
        this.fieldType = fieldType;
    }

    public Boolean getConfirm() {
        return confirm;
    }

    public void setConfirm(Boolean confirm) {
        this.confirm = confirm;
    }
}
