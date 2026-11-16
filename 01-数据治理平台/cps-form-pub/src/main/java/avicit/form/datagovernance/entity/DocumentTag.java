package avicit.form.datagovernance.entity;

/**
 * 文档标签关联表实体 (DOCUMENT_TAG)
 *
 * @author datagovernance Team
 */
public class DocumentTag {

    private Long id;
    private Long documentId;
    private String tagType;
    private String tagCode;
    private String tagValue;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getDocumentId() { return documentId; }
    public void setDocumentId(Long documentId) { this.documentId = documentId; }

    public String getTagType() { return tagType; }
    public void setTagType(String tagType) { this.tagType = tagType; }

    public String getTagCode() { return tagCode; }
    public void setTagCode(String tagCode) { this.tagCode = tagCode; }

    public String getTagValue() { return tagValue; }
    public void setTagValue(String tagValue) { this.tagValue = tagValue; }
}
