package avicit.form.datagovernance.entity;

import avicit.form.datagovernance.entity.BaseEntity;

/**
 * 资产标签关联实体 (ASSET_TAG_RELATION)
 *
 * <p>记录业务对象与标签的多对多标注关系，含标注人与标注时间。
 * 继承 {@link BaseEntity}，自动获得 id/createTime 等审计字段（本表仅含 ID 与 CREATE_TIME）。</p>
 *
 * <p><b>字段与数据库列映射</b>：</p>
 * <ul>
 *   <li>businessObjectId ↔ BUSINESS_OBJECT_ID 业务对象ID</li>
 *   <li>tagId ↔ TAG_ID 标签ID</li>
 *   <li>taggedBy ↔ TAGGED_BY 标注人</li>
 *   <li>taggedTime ↔ TAGGED_TIME 标注时间</li>
 * </ul>
 *
 * @author datagovernance Team
 * @since 2026-07-28
 */
public class AssetTagRelation extends BaseEntity {

    private static final long serialVersionUID = 1L;

    /** 关联业务对象ID（关联 BUSINESS_OBJECT） */
    private Long businessObjectId;
    /** 标签ID（关联 ASSET_TAG） */
    private Long tagId;
    /** 标注人用户ID */
    private String taggedBy;
    /** 标注时间（yyyy-MM-dd HH:mm:ss） */
    private String taggedTime;

    public Long getBusinessObjectId() { return businessObjectId; }
    public void setBusinessObjectId(Long businessObjectId) { this.businessObjectId = businessObjectId; }

    public Long getTagId() { return tagId; }
    public void setTagId(Long tagId) { this.tagId = tagId; }

    public String getTaggedBy() { return taggedBy; }
    public void setTaggedBy(String taggedBy) { this.taggedBy = taggedBy; }

    public String getTaggedTime() { return taggedTime; }
    public void setTaggedTime(String taggedTime) { this.taggedTime = taggedTime; }
}
