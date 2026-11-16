package avicit.form.resultshare.dto;

import avicit.form.resultshare.entity.ResultDictItem;
import org.springframework.beans.BeanUtils;

import java.io.Serializable;

/**
 * 新增字典项请求（POST /api/form/result-dict-item）。
 *
 * @author resultshare Team
 * @since 2026-09-23
 */
public class ResultDictItemCreateRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 所属字典编码 */
    private String dictCode;

    /** 项值（存库值） */
    private String itemValue;

    /** 项显示名 */
    private String itemLabel;

    private Long sortNo;

    /** ENABLED / DISABLED */
    private String status;

    public ResultDictItem toEntity() {
        ResultDictItem e = new ResultDictItem();
        BeanUtils.copyProperties(this, e);
        return e;
    }

    public String getDictCode() {
        return dictCode;
    }

    public void setDictCode(String dictCode) {
        this.dictCode = dictCode;
    }

    public String getItemValue() {
        return itemValue;
    }

    public void setItemValue(String itemValue) {
        this.itemValue = itemValue;
    }

    public String getItemLabel() {
        return itemLabel;
    }

    public void setItemLabel(String itemLabel) {
        this.itemLabel = itemLabel;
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
