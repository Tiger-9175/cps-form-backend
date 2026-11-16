package avicit.form.datagovernance.dto;

/**
 * 数据标准绑定 - 请求 DTO
 *
 * <p>用于 POST /api/form/standard-binding/bind 端点。</p>
 *
 * <p>注意：Service 层 bind 仍接收 Map，Controller 内将本 DTO 转为 Map 透传。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-28
 */
public class StandardBindRequest {

    /** 标准条目 ID */
    private Long itemId;
    /** 表名 */
    private String tableName;
    /** 列名 */
    private String columnName;
    /** 表空间名（TABLESPACE_NAME），用于拼接物理唯一锚点键，可选 */
    private String tablespaceName;
    /** 绑定类型 */
    private String bindType;
    /** 操作人 */
    private String operator;

    public Long getItemId() { return itemId; }
    public void setItemId(Long itemId) { this.itemId = itemId; }

    public String getTableName() { return tableName; }
    public void setTableName(String tableName) { this.tableName = tableName; }

    public String getColumnName() { return columnName; }
    public void setColumnName(String columnName) { this.columnName = columnName; }

    public String getTablespaceName() { return tablespaceName; }
    public void setTablespaceName(String tablespaceName) { this.tablespaceName = tablespaceName; }

    public String getBindType() { return bindType; }
    public void setBindType(String bindType) { this.bindType = bindType; }

    public String getOperator() { return operator; }
    public void setOperator(String operator) { this.operator = operator; }
}
