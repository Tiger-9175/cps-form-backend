package avicit.form.resultshare.entity;

import avicit.form.resultshare.entity.BaseEntity;

/**
 * ResultCategory —— 对应表 RESULT_CATEGORY（列注释取自库内 COMMENT）
 *
 * <p>主键 / 创建时间 / 更新时间 / 创建人 / 更新人 继承自 {@link BaseEntity}。</p>
 */
public class ResultCategory extends BaseEntity {

    private static final long serialVersionUID = 1L;

    /** 种类标识，创建后不可修改 */
    private String categoryCode;

    /** 显示名，可修改 */
    private String categoryName;

    /** 父节点，NULL=根 */
    private Long parentId;

    /** 层级：1/2/3（最多 3 层，PRD Q8） */
    private Long levelNo;

    /** 是否可挂成果：L1=0，L2/L3=1 */
    private String canHoldData;

    /** 是否系统预置（预置不可删，仅可停用） */
    private String isSystem;

    /** business 端可否上传附件 */
    private String allowUserUpload;

    /** business 端可否新增成果（默认否，PRD Q2 / 决策 A6） */
    private String allowUserCreate;

    private Long sortNo;

    /** ENABLED/DISABLED（停用≠删除） */
    private String status;

    private String remark;

    public String getCategoryCode() {
        return categoryCode;
    }

    public void setCategoryCode(String categoryCode) {
        this.categoryCode = categoryCode;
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

    public Long getLevelNo() {
        return levelNo;
    }

    public void setLevelNo(Long levelNo) {
        this.levelNo = levelNo;
    }

    public String getCanHoldData() {
        return canHoldData;
    }

    public void setCanHoldData(String canHoldData) {
        this.canHoldData = canHoldData;
    }

    public String getIsSystem() {
        return isSystem;
    }

    public void setIsSystem(String isSystem) {
        this.isSystem = isSystem;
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
