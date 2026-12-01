package avicit.form.resultshare.dto;

import avicit.form.resultshare.entity.ResultFieldDef;
import org.springframework.beans.BeanUtils;

import java.io.Serializable;

/**
 * 编辑字段定义请求（PUT /api/form/result-field-def/{id}）。
 *
 * <p>{@code fieldKey} 是墓碑机制的基石，<b>创建后永不可改</b>：
 * 本请求携带该字段仅用于"变更检测"（服务端发现不一致即抛异常），
 * {@link #toEntity()} 会显式将其置空，避免污染存储键。</p>
 *
 * @author resultshare Team
 * @since 2026-09-23
 */
public class ResultFieldDefUpdateRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 字段键（仅用于变更检测，服务端不会更新它） */
    private String fieldKey;

    private String fieldName;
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
    private String optionsSource;
    private String dictCode;
    private String status;

    /** 转换为实体（fieldKey 强制置空，不可改） */
    public ResultFieldDef toEntity() {
        ResultFieldDef e = new ResultFieldDef();
        BeanUtils.copyProperties(this, e);
        e.setFieldKey(null);
        return e;
    }

    public String getFieldKey() {
        return fieldKey;
    }

    public void setFieldKey(String fieldKey) {
        this.fieldKey = fieldKey;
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

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }
}
