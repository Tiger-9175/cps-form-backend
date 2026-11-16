package avicit.form.datagovernance.entity;

import avicit.form.datagovernance.entity.BaseEntity;

/**
 * 物理模型标签关联 (DM_MODEL_TAG)
 *
 * <p>三层建模体系第三层 — 物理模型表的标签挂载。
 * 在物理建模阶段为表配置设计态标签，包括业务标签、
 * 资产分类、安全标签、技术标签等多维度标签体系。</p>
 *
 * <p>标签字典来源：配置与字典模块（MetaConfigCenter）。</p>
 *
 * <p>标签类型说明：</p>
 * <ul>
 *   <li>BUSINESS — 业务标签（如：核心资产、重要资产、共享资产）</li>
 *   <li>SECURITY — 安全标签（如：敏感数据、机密数据、需审计）</li>
 *   <li>TECHNICAL — 技术标签（如：高频访问、大批量、实时更新）</li>
 *   <li>ASSET_CATEGORY — 资产分类标签（GB/T 47949 三级分类）</li>
 * </ul>
 *
 * @author datagovernance Team
 * @since 2026-08-12
 */
public class ModelTableTag extends BaseEntity {

    /** 所属物理模型表ID */
    private Long tableId;

    /** 标签类型：BUSINESS / SECURITY / TECHNICAL / ASSET_CATEGORY */
    private String tagType;

    /** 标签编码（关联标签字典） */
    private String tagCode;

    /** 标签名称（冗余字段，减少联表查询） */
    private String tagName;

    /** 标签颜色（冗余字段，用于前端展示） */
    private String tagColor;

    /** 排序序号 */
    private Integer sortOrder;

    // ==================== Getter / Setter ====================

    public Long getTableId() {
        return tableId;
    }

    public void setTableId(Long tableId) {
        this.tableId = tableId;
    }

    public String getTagType() {
        return tagType;
    }

    public void setTagType(String tagType) {
        this.tagType = tagType;
    }

    public String getTagCode() {
        return tagCode;
    }

    public void setTagCode(String tagCode) {
        this.tagCode = tagCode;
    }

    public String getTagName() {
        return tagName;
    }

    public void setTagName(String tagName) {
        this.tagName = tagName;
    }

    public String getTagColor() {
        return tagColor;
    }

    public void setTagColor(String tagColor) {
        this.tagColor = tagColor;
    }

    public Integer getSortOrder() {
        return sortOrder;
    }

    public void setSortOrder(Integer sortOrder) {
        this.sortOrder = sortOrder;
    }
}
