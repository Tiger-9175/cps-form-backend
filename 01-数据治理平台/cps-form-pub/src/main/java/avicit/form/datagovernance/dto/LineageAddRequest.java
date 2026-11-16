package avicit.form.datagovernance.dto;

import javax.validation.constraints.NotBlank;

/**
 * 血缘关系新增请求 DTO
 *
 * <p>用于 POST /api/form/lineage/add 端点的请求体。</p>
 *
 * <p>当前 Service 层 addLineage 方法仍接收 Map，Controller 内将本 DTO 转为 Map 透传。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-28
 */
public class LineageAddRequest {

    /** 源表名，必填 */
    @NotBlank
    private String sourceTable;
    /** 目标表名，必填 */
    @NotBlank
    private String targetTable;
    /** 源表所在表空间，可选 */
    private String sourceTablespace;
    /** 目标表所在表空间，可选 */
    private String targetTablespace;
    /** 关系类型，可选 */
    private String relationType;
    /** 备注，可选 */
    private String remark;
    /** 操作人，可选 */
    private String operator;

    public String getSourceTable() { return sourceTable; }
    public void setSourceTable(String sourceTable) { this.sourceTable = sourceTable; }

    public String getTargetTable() { return targetTable; }
    public void setTargetTable(String targetTable) { this.targetTable = targetTable; }

    public String getSourceTablespace() { return sourceTablespace; }
    public void setSourceTablespace(String sourceTablespace) { this.sourceTablespace = sourceTablespace; }

    public String getTargetTablespace() { return targetTablespace; }
    public void setTargetTablespace(String targetTablespace) { this.targetTablespace = targetTablespace; }

    public String getRelationType() { return relationType; }
    public void setRelationType(String relationType) { this.relationType = relationType; }

    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }

    public String getOperator() { return operator; }
    public void setOperator(String operator) { this.operator = operator; }
}
