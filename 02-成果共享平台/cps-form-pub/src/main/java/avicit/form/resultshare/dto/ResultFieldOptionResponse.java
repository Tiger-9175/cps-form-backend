package avicit.form.resultshare.dto;

import avicit.form.resultshare.entity.ResultFieldOption;

import java.io.Serializable;

/**
 * 字段静态枚举选项响应。
 *
 * @author resultshare Team
 * @since 2026-09-23
 */
public class ResultFieldOptionResponse implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
    private Long fieldId;
    private String optionValue;
    private String optionLabel;
    private Long sortNo;
    private String status;

    public static ResultFieldOptionResponse from(ResultFieldOption e) {
        if (e == null) {
            return null;
        }
        ResultFieldOptionResponse r = new ResultFieldOptionResponse();
        r.id = e.getId();
        r.fieldId = e.getFieldId();
        r.optionValue = e.getOptionValue();
        r.optionLabel = e.getOptionLabel();
        r.sortNo = e.getSortNo();
        r.status = e.getStatus();
        return r;
    }

    /** 由字典项包装为选项（OPTIONS_SOURCE=DICT 时复用同一响应结构） */
    public static ResultFieldOptionResponse of(String value, String label) {
        ResultFieldOptionResponse r = new ResultFieldOptionResponse();
        r.optionValue = value;
        r.optionLabel = label;
        r.status = "ENABLED";
        return r;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getFieldId() {
        return fieldId;
    }

    public void setFieldId(Long fieldId) {
        this.fieldId = fieldId;
    }

    public String getOptionValue() {
        return optionValue;
    }

    public void setOptionValue(String optionValue) {
        this.optionValue = optionValue;
    }

    public String getOptionLabel() {
        return optionLabel;
    }

    public void setOptionLabel(String optionLabel) {
        this.optionLabel = optionLabel;
    }

    public Long getSortNo() {
        return sortNo;
    }

    public void setSortNo(Long sortNo) {
        this.sortNo = sortNo;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }
}
