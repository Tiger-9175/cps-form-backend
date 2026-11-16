package avicit.form.resultshare.dto;

import avicit.form.resultshare.entity.ResultFieldOption;
import org.springframework.beans.BeanUtils;

import java.io.Serializable;

/**
 * 新增字段静态枚举选项请求（POST /api/form/result-field-option）。
 *
 * @author resultshare Team
 * @since 2026-09-23
 */
public class ResultFieldOptionCreateRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 归属字段定义 ID */
    private Long fieldId;

    /** 选项值（存库值） */
    private String optionValue;

    /** 选项显示名 */
    private String optionLabel;

    private Long sortNo;

    /** ENABLED / DISABLED */
    private String status;

    public ResultFieldOption toEntity() {
        ResultFieldOption e = new ResultFieldOption();
        BeanUtils.copyProperties(this, e);
        return e;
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
