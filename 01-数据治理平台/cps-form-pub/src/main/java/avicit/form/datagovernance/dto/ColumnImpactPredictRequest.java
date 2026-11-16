package avicit.form.datagovernance.dto;

import javax.validation.constraints.NotBlank;

/**
 * 字段变更影响预测 - 请求 DTO
 *
 * <p>用于 POST /api/form/column-lineage/predict-impact 端点。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-28
 */
public class ColumnImpactPredictRequest {

    /** 表名 */
    @NotBlank
    private String tableName;
    /** 字段名 */
    @NotBlank
    private String columnName;
    /** 变更类型：MODIFY_TYPE(类型变更) / DROP_COLUMN(删除字段) / RENAME_COLUMN(重命名字段) */
    private String changeType;

    public String getTableName() { return tableName; }
    public void setTableName(String tableName) { this.tableName = tableName; }

    public String getColumnName() { return columnName; }
    public void setColumnName(String columnName) { this.columnName = columnName; }

    public String getChangeType() { return changeType; }
    public void setChangeType(String changeType) { this.changeType = changeType; }
}
