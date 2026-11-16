package avicit.form.resultshare.dto;

import avicit.form.resultshare.entity.ResultFieldOption;
import org.springframework.beans.BeanUtils;

import java.io.Serializable;

/**
 * 编辑字段静态枚举选项请求（PUT /api/form/result-field-option/{id}）。
 *
 * <p>选项只能停用不能删（PRD §5.5）；本请求不含 {@code fieldId}（不可迁移归属）。</p>
 *
 * @author resultshare Team
 * @since 2026-09-23
 */
public class ResultFieldOptionUpdateRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    private String optionValue;
    private String optionLabel;
    private Long sortNo;

    /** ENABLED / DISABLED */
    private String status;

    public ResultFieldOption toEntity() {
        ResultFieldOption e = new ResultFieldOption();
        BeanUtils.copyProperties(this, e);
        return e;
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
