package avicit.form.resultshare.dto;

import avicit.form.resultshare.entity.ResultFieldDef;
import org.springframework.beans.BeanUtils;

import java.io.Serializable;

/**
 * 新增字段定义请求（POST /api/form/result-field-def）。
 *
 * <p>{@code fieldKey} 由系统生成（{@code field_%04d}），本请求<b>不含</b>该字段。</p>
 *
 * @author resultshare Team
 * @since 2026-09-23
 */
public class ResultFieldDefCreateRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 归属分类（须为可挂成果节点） */
    private Long categoryId;

    /** 显示名 */
    private String fieldName;

    /** 类型码（12 种之一） */
    private String fieldType;

    private String isRequired;
    private String validateRule;
    private String validateMessage;
    private String showInList;
    private String showInForm;
    private String showInDetail;
    private String isFilterable;
    private String isSearchable;

    /** 是否作为成果列表默认排序字段（1/0）；仅 DATE / DATETIME / SELECT 有效 */
    private String isDefaultSort;

    /** 默认排序方向：ASC / DESC */
    private String defaultSortDir;

    private Long listWidth;
    private Long sortNo;
    private String placeholder;
    private String defaultValue;

    /** NONE / STATIC / DICT */
    private String optionsSource;

    /** OPTIONS_SOURCE=DICT 时的字典编码 */
    private String dictCode;

    public ResultFieldDef toEntity() {
        ResultFieldDef e = new ResultFieldDef();
        BeanUtils.copyProperties(this, e);
        return e;
    }

    public Long getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(Long categoryId) {
        this.categoryId = categoryId;
    }

    public String getFieldName() {
        return fieldName;
    }

    public void setFieldName(String fieldName) {
        this.fieldName = fieldName;
    }

    public String getFieldType() {
        return fieldType;
    }

    public void setFieldType(String fieldType) {
        this.fieldType = fieldType;
    }

    public String getIsRequired() {
        return isRequired;
    }

    public void setIsRequired(String isRequired) {
        this.isRequired = isRequired;
    }

    public String getValidateRule() {
        return validateRule;
    }

    public void setValidateRule(String validateRule) {
        this.validateRule = validateRule;
    }

    public String getValidateMessage() {
        return validateMessage;
    }

    public void setValidateMessage(String validateMessage) {
        this.validateMessage = validateMessage;
    }

    public String getShowInList() {
        return showInList;
    }

    public void setShowInList(String showInList) {
        this.showInList = showInList;
    }

    public String getShowInForm() {
        return showInForm;
    }

    public void setShowInForm(String showInForm) {
        this.showInForm = showInForm;
    }

    public String getShowInDetail() {
        return showInDetail;
    }

    public void setShowInDetail(String showInDetail) {
        this.showInDetail = showInDetail;
    }

    public String getIsFilterable() {
        return isFilterable;
    }

    public void setIsFilterable(String isFilterable) {
        this.isFilterable = isFilterable;
    }

    public String getIsSearchable() {
        return isSearchable;
    }

    public void setIsSearchable(String isSearchable) {
        this.isSearchable = isSearchable;
    }

    public String getIsDefaultSort() {
        return isDefaultSort;
    }

    public void setIsDefaultSort(String isDefaultSort) {
        this.isDefaultSort = isDefaultSort;
    }

    public String getDefaultSortDir() {
        return defaultSortDir;
    }

    public void setDefaultSortDir(String defaultSortDir) {
        this.defaultSortDir = defaultSortDir;
    }

    public Long getListWidth() {
        return listWidth;
    }

    public void setListWidth(Long listWidth) {
        this.listWidth = listWidth;
    }

    public Long getSortNo() {
        return sortNo;
    }

    public void setSortNo(Long sortNo) {
        this.sortNo = sortNo;
    }

    public String getPlaceholder() {
        return placeholder;
    }

    public void setPlaceholder(String placeholder) {
        this.placeholder = placeholder;
    }

    public String getDefaultValue() {
        return defaultValue;
    }

    public void setDefaultValue(String defaultValue) {
        this.defaultValue = defaultValue;
    }

    public String getOptionsSource() {
        return optionsSource;
    }

    public void setOptionsSource(String optionsSource) {
        this.optionsSource = optionsSource;
    }

    public String getDictCode() {
        return dictCode;
    }

    public void setDictCode(String dictCode) {
        this.dictCode = dictCode;
    }
}
