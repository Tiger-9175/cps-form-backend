package avicit.form.datagovernance.entity;

import avicit.form.datagovernance.entity.BaseEntity;

/**
 * 业务标签实体 (DM_BUSINESS_TAG)
 *
 * <p>数据治理平台业务标签管理。用于为数据资产、业务对象等打标，
 * 支持业务标签、安全标签、技术标签等多维度标签体系。
 * 标签编码（tagCode）全局唯一，作为标签的业务主键。</p>
 *
 * <p>标签类型说明：</p>
 * <ul>
 *   <li>BUSINESS — 业务标签（如：核心资产、重要资产）</li>
 *   <li>SECURITY — 安全标签（如：敏感数据、机密数据）</li>
 *   <li>TECHNICAL — 技术标签（如：高频访问、实时更新）</li>
 * </ul>
 *
 * @author datagovernance Team
 * @since 2026-08-12
 */
public class BusinessTag extends BaseEntity {

    /** 标签名称（中文展示名） */
    private String tagName;

    /** 标签编码（全局唯一，业务主键） */
    private String tagCode;

    /** 标签类型：BUSINESS / SECURITY / TECHNICAL */
    private String tagType;

    /** 标签颜色（前端展示用，如 red、blue） */
    private String tagColor;

    /** 标签描述 */
    private String description;

    /** 排序序号（升序） */
    private Integer sortOrder;

    /** 状态：ACTIVE 启用 / INACTIVE 禁用 */
    private String status;

    // ==================== Getter / Setter ====================

    public String getTagName() {
        return tagName;
    }

    public void setTagName(String tagName) {
        this.tagName = tagName;
    }

    public String getTagCode() {
        return tagCode;
    }

    public void setTagCode(String tagCode) {
        this.tagCode = tagCode;
    }

    public String getTagType() {
        return tagType;
    }

    public void setTagType(String tagType) {
        this.tagType = tagType;
    }

    public String getTagColor() {
        return tagColor;
    }

    public void setTagColor(String tagColor) {
        this.tagColor = tagColor;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public Integer getSortOrder() {
        return sortOrder;
    }

    public void setSortOrder(Integer sortOrder) {
        this.sortOrder = sortOrder;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }
}
