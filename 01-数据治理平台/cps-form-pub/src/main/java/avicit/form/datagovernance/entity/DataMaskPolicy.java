package avicit.form.datagovernance.entity;

import java.io.Serializable;
import java.util.Date;

/**
 * 数据脱敏策略实体 (DATA_MASK_POLICY)
 * <p>
 * 按分级编码（GRADE_CODE）关联 CLASSIFICATION_GRADE 表，
 * 定义各等级数据的默认脱敏规则。支持 FULL_MASK / PARTIAL_MASK / CHAR_REPLACE。
 * </p>
 *
 * @author datagovernance Team
 * @since 2026-07-23
 */
public class DataMaskPolicy implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
    private String policyName;
    private String gradeCode;      // 关联 CLASSIFICATION_GRADE.GRADE_CODE
    private String maskType;       // FULL_MASK / PARTIAL_MASK / CHAR_REPLACE
    private String maskConfig;     // JSON: {"prefixKeep":3,"suffixKeep":4,"maskChar":"*"}
    private String scope;          // TABLE / COLUMN
    private String enabled;        // Y / N
    private Integer sortOrder;
    private String description;
    private Date createTime;
    private Date updateTime;

    // ======== Getter / Setter ========

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getPolicyName() { return policyName; }
    public void setPolicyName(String policyName) { this.policyName = policyName; }

    public String getGradeCode() { return gradeCode; }
    public void setGradeCode(String gradeCode) { this.gradeCode = gradeCode; }

    public String getMaskType() { return maskType; }
    public void setMaskType(String maskType) { this.maskType = maskType; }

    public String getMaskConfig() { return maskConfig; }
    public void setMaskConfig(String maskConfig) { this.maskConfig = maskConfig; }

    public String getScope() { return scope; }
    public void setScope(String scope) { this.scope = scope; }

    public String getEnabled() { return enabled; }
    public void setEnabled(String enabled) { this.enabled = enabled; }

    public Integer getSortOrder() { return sortOrder; }
    public void setSortOrder(Integer sortOrder) { this.sortOrder = sortOrder; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public Date getCreateTime() { return createTime; }
    public void setCreateTime(Date createTime) { this.createTime = createTime; }

    public Date getUpdateTime() { return updateTime; }
    public void setUpdateTime(Date updateTime) { this.updateTime = updateTime; }
}
