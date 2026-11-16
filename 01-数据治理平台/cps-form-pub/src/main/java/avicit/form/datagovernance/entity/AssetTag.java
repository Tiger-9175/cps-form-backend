package avicit.form.datagovernance.entity;

import avicit.form.datagovernance.entity.BaseEntity;

/**
 * 资产标签实体 (ASSET_TAG)
 *
 * <p>记录数据资产的标签定义，支持树形层级（通过 parentId）与多类型分类。
 * 继承 {@link BaseEntity}，自动获得 id/createTime/updateTime/createBy/updateBy 等审计字段。</p>
 *
 * <p><b>字段与数据库列映射</b>：</p>
 * <ul>
 *   <li>tagName ↔ TAG_NAME 标签名称</li>
 *   <li>tagCode ↔ TAG_CODE 标签编码</li>
 *   <li>tagType ↔ TAG_TYPE 标签类型</li>
 *   <li>tagColor ↔ TAG_COLOR 标签颜色</li>
 *   <li>parentId ↔ PARENT_ID 父标签ID</li>
 *   <li>sortOrder ↔ SORT_ORDER 排序</li>
 *   <li>status ↔ STATUS 状态</li>
 * </ul>
 *
 * @author datagovernance Team
 * @since 2026-07-28
 */
public class AssetTag extends BaseEntity {

    private static final long serialVersionUID = 1L;

    /** 标签名称 */
    private String tagName;
    /** 标签编码（唯一） */
    private String tagCode;
    /** 标签类型：business-业务类 / security-安全类 / domain-领域类 / custom-自定义 */
    private String tagType;
    /** 标签颜色（前端展示用，如 #1890FF） */
    private String tagColor;
    /** 描述说明 */
    private String description;
    /** 父标签ID（构建标签树，0表示根节点） */
    private Long parentId;
    /** 排序号 */
    private Integer sortOrder;
    /** 状态：enabled-启用 / disabled-禁用 */
    private String status;

    public String getTagName() { return tagName; }
    public void setTagName(String tagName) { this.tagName = tagName; }

    public String getTagCode() { return tagCode; }
    public void setTagCode(String tagCode) { this.tagCode = tagCode; }

    public String getTagType() { return tagType; }
    public void setTagType(String tagType) { this.tagType = tagType; }

    public String getTagColor() { return tagColor; }
    public void setTagColor(String tagColor) { this.tagColor = tagColor; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public Long getParentId() { return parentId; }
    public void setParentId(Long parentId) { this.parentId = parentId; }

    public Integer getSortOrder() { return sortOrder; }
    public void setSortOrder(Integer sortOrder) { this.sortOrder = sortOrder; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}
