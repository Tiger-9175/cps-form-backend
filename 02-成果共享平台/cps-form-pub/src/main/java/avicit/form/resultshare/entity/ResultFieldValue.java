package avicit.form.resultshare.entity;

import avicit.form.resultshare.entity.BaseEntity;

/**
 * ResultFieldValue —— 对应表 RESULT_FIELD_VALUE（列注释取自库内 COMMENT）
 *
 * <p>主键 / 创建时间 / 更新时间 / 创建人 / 更新人 继承自 {@link BaseEntity}。</p>
 */
public class ResultFieldValue extends BaseEntity {

    private static final long serialVersionUID = 1L;

    /** 归属成果 */
    private Long resultId;

    /** 分类冗余（筛选用） */
    private Long categoryId;

    /** 字段键，与 RESULT_FIELD_DEF.FIELD_KEY 对应（fieldKey 不可变） */
    private String fieldKey;

    /** 类型冗余（渲染/排序用） */
    private String fieldType;

    /** 文本形态（TEXT/SELECT/...） */
    private String valueText;

    /** 数值形态（NUMBER/排序） */
    private java.math.BigDecimal valueNum;

    /** 日期形态（DATE/DATETIME 排序） */
    private String valueDate;

    /** 多值字段的序号 */
    private Long sortNo;

    public Long getResultId() {
        return resultId;
    }

    public void setResultId(Long resultId) {
        this.resultId = resultId;
    }

    public Long getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(Long categoryId) {
        this.categoryId = categoryId;
    }

    public String getFieldKey() {
        return fieldKey;
    }

    public void setFieldKey(String fieldKey) {
        this.fieldKey = fieldKey;
    }

    public String getFieldType() {
        return fieldType;
    }

    public void setFieldType(String fieldType) {
        this.fieldType = fieldType;
    }

    public String getValueText() {
        return valueText;
    }

    public void setValueText(String valueText) {
        this.valueText = valueText;
    }

    public java.math.BigDecimal getValueNum() {
        return valueNum;
    }

    public void setValueNum(java.math.BigDecimal valueNum) {
        this.valueNum = valueNum;
    }

    public String getValueDate() {
        return valueDate;
    }

    public void setValueDate(String valueDate) {
        this.valueDate = valueDate;
    }

    public Long getSortNo() {
        return sortNo;
    }

    public void setSortNo(Long sortNo) {
        this.sortNo = sortNo;
    }

}
