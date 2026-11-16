package avicit.form.datagovernance.dto;

import com.fasterxml.jackson.annotation.JsonAlias;

/**
 * 业务域 - 更新请求 DTO
 *
 * <p>包含 id 及所有业务字段。</p>
 *
 * <p><b>前端字段兼容</b>：owner 字段通过 {@link JsonAlias} 别名映射到 ownerUser。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-28
 */
public class BusinessDomainUpdateRequest {

    /** 主键 ID */
    private Long id;

    /** 域编码 */
    private String domainCode;

    /** 域名 */
    private String domainName;

    /** 描述 */
    private String description;

    /** 父节点ID */
    private Long parentId;

    /** 负责人（兼容前端 owner 字段） */
    @JsonAlias("owner")
    private String ownerUser;

    /** 排序 */
    private Integer sortOrder;

    /**
     * 节点类型（DOMAIN/FLOW_GROUP/FLOW/SUBJECT/TOPIC/ENTITY）
     * 见 {@link avicit.form.datagovernance.common.dto.NodeTypeEnum}
     */
    private String nodeType;

    /**
     * 轨道类型（PROCESS/SUBJECT/UNDEFINED）
     * 见 {@link avicit.form.datagovernance.common.dto.TrackTypeEnum}
     */
    private String trackType;

    // ===== V5.7 权责划分字段（数据负责人沿用 ownerUser） =====
    /** 业务负责单位 */
    private String bizOwnerDept;
    /** 业务负责领导 */
    private String bizOwnerLeader;
    /** 业务责任人 */
    private String bizOwnerUser;
    /** IT负责单位 */
    private String itOwnerDept;
    /** IT负责领导 */
    private String itOwnerLeader;
    /** IT责任人 */
    private String itOwnerUser;
    /** 数据负责单位 */
    private String dataOwnerDept;
    /** 数据负责领导 */
    private String dataOwnerLeader;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getDomainCode() { return domainCode; }
    public void setDomainCode(String domainCode) { this.domainCode = domainCode; }

    public String getDomainName() { return domainName; }
    public void setDomainName(String domainName) { this.domainName = domainName; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public Long getParentId() { return parentId; }
    public void setParentId(Long parentId) { this.parentId = parentId; }

    public String getOwnerUser() { return ownerUser; }
    public void setOwnerUser(String ownerUser) { this.ownerUser = ownerUser; }

    public Integer getSortOrder() { return sortOrder; }
    public void setSortOrder(Integer sortOrder) { this.sortOrder = sortOrder; }

    public String getNodeType() { return nodeType; }
    public void setNodeType(String nodeType) { this.nodeType = nodeType; }

    public String getTrackType() { return trackType; }
    public void setTrackType(String trackType) { this.trackType = trackType; }

    // ===== V5.7 权责划分字段 getter/setter =====
    public String getBizOwnerDept() { return bizOwnerDept; }
    public void setBizOwnerDept(String bizOwnerDept) { this.bizOwnerDept = bizOwnerDept; }

    public String getBizOwnerLeader() { return bizOwnerLeader; }
    public void setBizOwnerLeader(String bizOwnerLeader) { this.bizOwnerLeader = bizOwnerLeader; }

    public String getBizOwnerUser() { return bizOwnerUser; }
    public void setBizOwnerUser(String bizOwnerUser) { this.bizOwnerUser = bizOwnerUser; }

    public String getItOwnerDept() { return itOwnerDept; }
    public void setItOwnerDept(String itOwnerDept) { this.itOwnerDept = itOwnerDept; }

    public String getItOwnerLeader() { return itOwnerLeader; }
    public void setItOwnerLeader(String itOwnerLeader) { this.itOwnerLeader = itOwnerLeader; }

    public String getItOwnerUser() { return itOwnerUser; }
    public void setItOwnerUser(String itOwnerUser) { this.itOwnerUser = itOwnerUser; }

    public String getDataOwnerDept() { return dataOwnerDept; }
    public void setDataOwnerDept(String dataOwnerDept) { this.dataOwnerDept = dataOwnerDept; }

    public String getDataOwnerLeader() { return dataOwnerLeader; }
    public void setDataOwnerLeader(String dataOwnerLeader) { this.dataOwnerLeader = dataOwnerLeader; }

}