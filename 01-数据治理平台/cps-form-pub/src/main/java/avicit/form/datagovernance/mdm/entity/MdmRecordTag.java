package avicit.form.datagovernance.mdm.entity;

import java.io.Serializable;

/**
 * 主数据记录标签关联实体（2026-11-23）。
 *
 * <p>与 {@link MdmDomainTag} 同构，作用于单条主数据记录。
 * 额外冗余 DOMAIN_ID 便于按域聚合标签分布（驾驶舱用）。</p>
 *
 * @author datagovernance Team
 */
public class MdmRecordTag implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
    /** 主数据记录 ID */
    private Long recordId;
    /** 所属主数据域 ID（冗余，便于按域统计） */
    private Long domainId;
    /** 标签 ID（指向 DG_ASSET_TAG.ID） */
    private Long tagId;
    private String taggedBy;
    private String taggedTime;
    private String createTime;

    // ===== 联表带出的标签信息（查询用，不落库） =====
    private String tagCode;
    private String tagName;
    private String tagType;
    private String tagColor;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getRecordId() { return recordId; }
    public void setRecordId(Long recordId) { this.recordId = recordId; }

    public Long getDomainId() { return domainId; }
    public void setDomainId(Long domainId) { this.domainId = domainId; }

    public Long getTagId() { return tagId; }
    public void setTagId(Long tagId) { this.tagId = tagId; }

    public String getTaggedBy() { return taggedBy; }
    public void setTaggedBy(String taggedBy) { this.taggedBy = taggedBy; }

    public String getTaggedTime() { return taggedTime; }
    public void setTaggedTime(String taggedTime) { this.taggedTime = taggedTime; }

    public String getCreateTime() { return createTime; }
    public void setCreateTime(String createTime) { this.createTime = createTime; }

    public String getTagCode() { return tagCode; }
    public void setTagCode(String tagCode) { this.tagCode = tagCode; }

    public String getTagName() { return tagName; }
    public void setTagName(String tagName) { this.tagName = tagName; }

    public String getTagType() { return tagType; }
    public void setTagType(String tagType) { this.tagType = tagType; }

    public String getTagColor() { return tagColor; }
    public void setTagColor(String tagColor) { this.tagColor = tagColor; }
}
