package avicit.form.datagovernance.entity;

import avicit.form.datagovernance.entity.BaseEntity;
import avicit.form.datagovernance.dto.NodeTypeEnum;
import avicit.form.datagovernance.dto.TrackTypeEnum;

import java.util.List;

/**
 * 业务域实体 (BUSINESS_DOMAIN)
 *
 * <p>继承 {@link BaseEntity}，自动获得 id/createTime/updateTime/createBy/updateBy 等审计字段。</p>
 *
 * <p>V5.0 改造：支持业务域双轨覆盖</p>
 * <ul>
 *   <li>nodeType - 节点类型（业务域/流程组/流程/主题域/数据主题/数据实体）</li>
 *   <li>trackType - 轨道类型（流程化/非流程化）</li>
 * </ul>
 *
 * @author datagovernance Team
 */
public class BusinessDomain extends BaseEntity {

    private static final long serialVersionUID = 1L;

    private String domainCode;
    private String domainName;
    private String description;
    private Long parentId;
    private String ownerUser;
    private Integer sortOrder;
    /**
     * 节点类型（DOMAIN/FLOW_GROUP/FLOW/SUBJECT/TOPIC/ENTITY）
     * 见 {@link NodeTypeEnum}
     */
    private String nodeType;
    /**
     * 轨道类型（PROCESS/SUBJECT/UNDEFINED）
     * 见 {@link TrackTypeEnum}
     */
    private String trackType;

    // ====== V5.7 权责划分字段（业务 / IT / 数据 三条责任线） ======
    // 说明：数据负责人沿用既有的 ownerUser（OWNER_USER 列），此处不再重复建列。
    /** 业务负责单位 */
    private String bizOwnerDept;
    /** 业务负责领导 */
    private String bizOwnerLeader;
    /** 业务责任人 */
    private String bizOwnerUser;
    /** IT负责单位（默认：流程与数字化部-数字化工程办） */
    private String itOwnerDept;
    /** IT负责领导 */
    private String itOwnerLeader;
    /** IT责任人 */
    private String itOwnerUser;
    /** 数据负责单位（默认：流程与数字化部-数据治理办） */
    private String dataOwnerDept;
    /** 数据负责领导 */
    private String dataOwnerLeader;

    /** 子节点列表（Java 层构建树形结构，非数据库字段） */
    private List<BusinessDomain> children;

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

    // ====== V5.7 权责划分字段 getter/setter ======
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

    public List<BusinessDomain> getChildren() { return children; }
    public void setChildren(List<BusinessDomain> children) { this.children = children; }
}
