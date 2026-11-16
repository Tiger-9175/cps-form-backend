package avicit.form.resultshare.dto;

import avicit.form.resultshare.common.PageQuery;

import java.util.ArrayList;
import java.util.List;

/**
 * 动态列表 / 全局检索 / 聚合列表 的查询入参（对应 02-架构设计 §3.1.5）。
 *
 * <p>继承 {@link PageQuery}（已含 {@code pageNum} 默认 1、{@code pageSize} 默认 20），
 * 不重复声明分页字段。</p>
 *
 * @author resultshare Team
 * @since 2026-09-23
 */
public class ResultQueryRequest extends PageQuery {

    /** 分类（NULL = 全部成果 / 聚合视图） */
    private Long categoryId;

    /** 全局关键词（命中 编号/名称/负责人/单位/标签/SEARCH_TEXT 六列） */
    private String keyword;

    /** 仅已发布（business 端强制 true） */
    private Boolean publishedOnly;

    /** 动态筛选条件（AND 组合） */
    private List<FieldFilter> filters = new ArrayList<FieldFilter>();

    /** 排序目标：固定安全列名（如 RESULT_CODE）或 filterable 字段键（如 field_0006） */
    private String orderBy;

    /** 排序方向：ASC / DESC（其他归一为 DESC） */
    private String orderDir;

    // ===== 驾驶舱钻取维度（主表冗余列，直查不走 EAV） =====

    /** 年度精确筛选（对应 RS_RECORD.YEAR_NO） */
    private String yearNo;

    /** 主承单位精确筛选（RS_RECORD.OWNER_ORG） */
    private String ownerOrg;

    /** 负责人精确筛选（RS_RECORD.OWNER_USER） */
    private String ownerUser;

    /** 记录状态筛选：DRAFT / PUBLISHED / UNPUBLISHED（publishedOnly 优先） */
    private String status;

    /** 仅看关键字段缺失的记录（驾驶舱「待完善」钻取） */
    private Boolean incompleteOnly;

    public String getYearNo() {
        return yearNo;
    }

    public void setYearNo(String yearNo) {
        this.yearNo = yearNo;
    }

    public String getOwnerOrg() {
        return ownerOrg;
    }

    public void setOwnerOrg(String ownerOrg) {
        this.ownerOrg = ownerOrg;
    }

    public String getOwnerUser() {
        return ownerUser;
    }

    public void setOwnerUser(String ownerUser) {
        this.ownerUser = ownerUser;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public Boolean getIncompleteOnly() {
        return incompleteOnly;
    }

    public void setIncompleteOnly(Boolean incompleteOnly) {
        this.incompleteOnly = incompleteOnly;
    }

    public Long getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(Long categoryId) {
        this.categoryId = categoryId;
    }

    public String getKeyword() {
        return keyword;
    }

    public void setKeyword(String keyword) {
        this.keyword = keyword;
    }

    public Boolean getPublishedOnly() {
        return publishedOnly;
    }

    public void setPublishedOnly(Boolean publishedOnly) {
        this.publishedOnly = publishedOnly;
    }

    public List<FieldFilter> getFilters() {
        return filters;
    }

    public void setFilters(List<FieldFilter> filters) {
        this.filters = filters;
    }

    public String getOrderBy() {
        return orderBy;
    }

    public void setOrderBy(String orderBy) {
        this.orderBy = orderBy;
    }

    public String getOrderDir() {
        return orderDir;
    }

    public void setOrderDir(String orderDir) {
        this.orderDir = orderDir;
    }
}
