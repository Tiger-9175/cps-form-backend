package avicit.form.datagovernance.mdm.entity;

import java.io.Serializable;

/**
 * 主数据域标签关联实体（2026-11-23）。
 *
 * <p>复用【配置与字典】的标签字典 {@code DG_ASSET_TAG}，仅存关联关系。
 * 一个主数据域可打多个标签，同一标签不可重复打（表上有唯一约束 DOMAIN_ID + TAG_ID）。</p>
 *
 * @author datagovernance Team
 */
public class MdmDomainTag implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
    /** 主数据域 ID */
    private Long domainId;
    /** 标签 ID（指向 DG_ASSET_TAG.ID） */
    private Long tagId;
    /** 打标人 */
    private String taggedBy;
    /** 打标时间 */
    private String taggedTime;
    private String createTime;

    // ===== 联表带出的标签信息（查询用，不落库） =====
    private String tagCode;
    private String tagName;
    private String tagType;
    private String tagColor;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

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
