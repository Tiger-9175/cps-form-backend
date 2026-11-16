package avicit.form.resultshare.dto;

import avicit.form.resultshare.entity.ResultCategory;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * 成果种类节点响应（树 / 列表 / 详情）。
 *
 * @author resultshare Team
 * @since 2026-09-23
 */
public class ResultCategoryResponse implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
    private String categoryCode;
    private String categoryName;
    private Long parentId;
    private Long levelNo;
    private String canHoldData;
    private String isSystem;
    private String allowUserUpload;
    private String allowUserCreate;
    private Long sortNo;
    private String status;
    private String remark;
    private String createTime;
    private String updateTime;

    /** 子节点（仅 tree() 填充） */
    private List<ResultCategoryResponse> children = new ArrayList<ResultCategoryResponse>();

    /**
     * 由实体构造响应（不含 children）。
     *
     * @param e 实体
     * @return 响应对象；入参为 null 时返回 null
     */
    public static ResultCategoryResponse from(ResultCategory e) {
        if (e == null) {
            return null;
        }
        ResultCategoryResponse r = new ResultCategoryResponse();
        r.id = e.getId();
        r.categoryCode = e.getCategoryCode();
        r.categoryName = e.getCategoryName();
        r.parentId = e.getParentId();
        r.levelNo = e.getLevelNo();
        r.canHoldData = e.getCanHoldData();
        r.isSystem = e.getIsSystem();
        r.allowUserUpload = e.getAllowUserUpload();
        r.allowUserCreate = e.getAllowUserCreate();
        r.sortNo = e.getSortNo();
        r.status = e.getStatus();
        r.remark = e.getRemark();
        r.createTime = e.getCreateTime();
        r.updateTime = e.getUpdateTime();
        return r;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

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

    public String getCreateTime() {
        return createTime;
    }

    public void setCreateTime(String createTime) {
        this.createTime = createTime;
    }

    public String getUpdateTime() {
        return updateTime;
    }

    public void setUpdateTime(String updateTime) {
        this.updateTime = updateTime;
    }

    public List<ResultCategoryResponse> getChildren() {
        return children;
    }

    public void setChildren(List<ResultCategoryResponse> children) {
        this.children = children;
    }
}
