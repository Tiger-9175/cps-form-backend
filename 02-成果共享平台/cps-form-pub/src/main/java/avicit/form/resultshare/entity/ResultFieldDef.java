package avicit.form.resultshare.entity;

import avicit.form.resultshare.entity.BaseEntity;

/**
 * ResultFieldDef —— 对应表 RESULT_FIELD_DEF（列注释取自库内 COMMENT）
 *
 * <p>主键 / 创建时间 / 更新时间 / 创建人 / 更新人 继承自 {@link BaseEntity}。</p>
 */
public class ResultFieldDef extends BaseEntity {

    private static final long serialVersionUID = 1L;

    /** 归属成果种类（绑定到可挂成果节点） */
    private Long categoryId;

    /** 字段键，系统生成（field_0001），创建后永不可改（墓碑机制基石） */
    private String fieldKey;

    private String fieldName;

    /** TEXT/TEXTAREA/RICH_TEXT/NUMBER/DATE/DATETIME/SELECT/MULTI_SELECT/USER/ORG/ATTACHMENT/TAGS */
    private String fieldType;

    /** 是否必填（1/0） */
    private String isRequired;

    private String validateRule;

    private String validateMessage;

    /** 是否列表列显示（1/0） */
    private String showInList;

    /** 是否表单显示（1/0） */
    private String showInForm;

    /** 是否详情页显示（1/0） */
    private String showInDetail;

    /** 是否作为筛选条件（1/0） */
    private String isFilterable;

    /** 是否参与全局关键词检索（1/0） */
    private String isSearchable;

    /**
     * 是否作为成果列表的默认排序字段（1/0）。
     *
     * <p>仅 DATE / DATETIME / SELECT 三种类型可开启；日期类优先级高于下拉单选。</p>
     */
    private String isDefaultSort;

    /** 默认排序方向：ASC（正序）/ DESC（倒序）；仅在 IS_DEFAULT_SORT='1' 时生效 */
    private String defaultSortDir;

    private Long listWidth;

    private Long sortNo;

    private String placeholder;

    private String defaultValue;

    /** 选项来源：NONE/STATIC/DICT */
    private String optionsSource;

    /** OPTIONS_SOURCE=DICT 时的字典编码 */
    private String dictCode;

    /** 预留：字段级权限（P2-06, PRD Q14） */
    private String isSensitive;

    /** 停用后从列表/表单/详情/筛选消失，但值表数据原样保留 */
    private String status;

    private String isSystem;

    /** 1=由数据同步维护（定义锁 + 值只读），0=平台自建（可编辑） */
    private String sourceType;

    /** 所属同步配置；解绑映射后置空并恢复可编辑 */
    private Long syncConfigId;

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

    public String getIsSensitive() {
        return isSensitive;
    }

    public void setIsSensitive(String isSensitive) {
        this.isSensitive = isSensitive;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getIsSystem() {
        return isSystem;
    }

    public void setIsSystem(String isSystem) {
        this.isSystem = isSystem;
    }

    public String getSourceType() {
        return sourceType;
    }

    public void setSourceType(String sourceType) {
        this.sourceType = sourceType;
    }

    public Long getSyncConfigId() {
        return syncConfigId;
    }

    public void setSyncConfigId(Long syncConfigId) {
        this.syncConfigId = syncConfigId;
    }

}
