package avicit.form.resultshare.dto;

import avicit.form.resultshare.entity.ResultCategory;
import org.springframework.beans.BeanUtils;

import java.io.Serializable;

/**
 * 编辑成果种类节点请求（PUT /api/form/result-category/{id}）。
 *
 * <p>注意：{@code categoryCode} 创建后不可修改，本请求<b>不含</b>该字段。</p>
 *
 * @author resultshare Team
 * @since 2026-09-23
 */
public class ResultCategoryUpdateRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 显示名 */
    private String categoryName;

    /** 父节点（移动节点用） */
    private Long parentId;

    /** 是否可挂成果（1/0） */
    private String canHoldData;

    /** business 端可否上传附件（1/0） */
    private String allowUserUpload;

    /** business 端可否新增成果（1/0） */
    private String allowUserCreate;

    private Long sortNo;

    /** ENABLED / DISABLED */
    private String status;

    private String remark;

    public ResultCategory toEntity() {
        ResultCategory e = new ResultCategory();
        BeanUtils.copyProperties(this, e);
        return e;
    }

    public String getCategoryName() {
        return categoryName;
    }

    public void setCategoryName(String categoryName) {
        this.categoryName = categoryName;
    }

    public Long getParentId() {
        return parentId;
    }

    public void setParentId(Long parentId) {
        this.parentId = parentId;
    }

    public String getCanHoldData() {
        return canHoldData;
    }

    public void setCanHoldData(String canHoldData) {
        this.canHoldData = canHoldData;
    }

    public String getAllowUserUpload() {
        return allowUserUpload;
    }

    public void setAllowUserUpload(String allowUserUpload) {
        this.allowUserUpload = allowUserUpload;
    }

    public String getAllowUserCreate() {
        return allowUserCreate;
    }

    public void setAllowUserCreate(String allowUserCreate) {
        this.allowUserCreate = allowUserCreate;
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

    public String getRemark() {
        return remark;
    }

    public void setRemark(String remark) {
        this.remark = remark;
    }
}
