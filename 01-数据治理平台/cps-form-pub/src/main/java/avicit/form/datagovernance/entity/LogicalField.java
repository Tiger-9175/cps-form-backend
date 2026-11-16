package avicit.form.datagovernance.entity;

import avicit.form.datagovernance.entity.BaseEntity;

/**
 * 逻辑字段 (DM_LOGICAL_FIELD)
 *
 * <p>三层建模体系第二层 — 逻辑表字段定义。
 * 使用抽象数据类型（非 Oracle 物理类型），关注业务语义而非物理存储。</p>
 *
 * <p>支持的抽象类型：</p>
 * <ul>
 *   <li>STRING — 字符串</li>
 *   <li>TEXT — 大文本</li>
 *   <li>INTEGER — 整数</li>
 *   <li>DECIMAL — 小数</li>
 *   <li>BOOLEAN — 布尔</li>
 *   <li>DATE — 日期</li>
 *   <li>TIMESTAMP — 时间戳</li>
 *   <li>BINARY — 二进制</li>
 * </ul>
 *
 * <p>派生为物理模型时的类型映射规则：</p>
 * <pre>
 *   STRING    → VARCHAR2(255)
 *   TEXT      → CLOB
 *   INTEGER   → NUMBER(10)
 *   DECIMAL   → NUMBER(15,2)
 *   BOOLEAN   → NUMBER(1)
 *   DATE      → DATE
 *   TIMESTAMP → TIMESTAMP
 *   BINARY    → BLOB
 * </pre>
 *
 * @author datagovernance Team
 * @since 2026-08-12
 */
public class LogicalField extends BaseEntity {

    /** 所属逻辑表ID */
    private Long tableId;

    /** 字段名（如 flight_no） */
    private String fieldName;

    /** 字段中文名 */
    private String fieldAlias;

    /** 抽象数据类型：STRING/TEXT/INTEGER/DECIMAL/BOOLEAN/DATE/TIMESTAMP/BINARY */
    private String abstractType;

    /** 字段长度（抽象层可选，用于约束） */
    private Integer fieldLength;

    /** 小数位（仅 DECIMAL 类型有效） */
    private Integer fieldScale;

    /** 关联数据元ID（可选，关联数据元管理模块） */
    private Long dataElementId;

    /** 关联数据元名称（冗余字段） */
    private String dataElementName;

    /** 字段锚点键（tableName.columnName），逻辑字段对标物理字段的身份引用 */
    private String anchorKey;

    /** 是否逻辑主键（1是/0否） */
    private Integer isPrimaryKey;

    /** 是否逻辑外键（1是/0否） */
    private Integer isForeignKey;

    /** 是否可空（1是/0否） */
    private Integer isNullable;

    /** 业务规则约束（如"取值范围 0-100"） */
    private String businessRule;

    /** 字段描述 */
    private String description;

    /** 排序序号 */
    private Integer sortOrder;

    // ==================== Getter / Setter ====================

    public Long getTableId() {
        return tableId;
    }

    public void setTableId(Long tableId) {
        this.tableId = tableId;
    }

    public String getFieldName() {
        return fieldName;
    }

    public void setFieldName(String fieldName) {
        this.fieldName = fieldName;
    }

    public String getFieldAlias() {
        return fieldAlias;
    }

    public void setFieldAlias(String fieldAlias) {
        this.fieldAlias = fieldAlias;
    }

    public String getAbstractType() {
        return abstractType;
    }

    public void setAbstractType(String abstractType) {
        this.abstractType = abstractType;
    }

    public Integer getFieldLength() {
        return fieldLength;
    }

    public void setFieldLength(Integer fieldLength) {
        this.fieldLength = fieldLength;
    }

    public Integer getFieldScale() {
        return fieldScale;
    }

    public void setFieldScale(Integer fieldScale) {
        this.fieldScale = fieldScale;
    }

    public Long getDataElementId() {
        return dataElementId;
    }

    public void setDataElementId(Long dataElementId) {
        this.dataElementId = dataElementId;
    }

    public String getDataElementName() {
        return dataElementName;
    }

    public void setDataElementName(String dataElementName) {
        this.dataElementName = dataElementName;
    }

    public String getAnchorKey() {
        return anchorKey;
    }

    public void setAnchorKey(String anchorKey) {
        this.anchorKey = anchorKey;
    }

    public Integer getIsPrimaryKey() {
        return isPrimaryKey;
    }

    public void setIsPrimaryKey(Integer isPrimaryKey) {
        this.isPrimaryKey = isPrimaryKey;
    }

    public Integer getIsForeignKey() {
        return isForeignKey;
    }

    public void setIsForeignKey(Integer isForeignKey) {
        this.isForeignKey = isForeignKey;
    }

    public Integer getIsNullable() {
        return isNullable;
    }

    public void setIsNullable(Integer isNullable) {
        this.isNullable = isNullable;
    }

    public String getBusinessRule() {
        return businessRule;
    }

    public void setBusinessRule(String businessRule) {
        this.businessRule = businessRule;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public Integer getSortOrder() {
        return sortOrder;
    }

    public void setSortOrder(Integer sortOrder) {
        this.sortOrder = sortOrder;
    }
}
