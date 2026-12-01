package avicit.form.resultshare.dto;

import avicit.form.resultshare.entity.ResultFieldDef;

import java.io.Serializable;

/**
 * 字段定义响应。驱动前端"列表列 / 筛选项 / 表单控件 / 详情项"的动态渲染。
 *
 * @author resultshare Team
 * @since 2026-09-23
 */
public class ResultFieldDefResponse implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
    private Long categoryId;
    private String fieldKey;
    private String fieldName;
    private String fieldType;

    /** 类型中文名（由 {@link FieldTypeEnum#getLabel()} 派生，便于前端展示） */
    private String fieldTypeLabel;

    private String isRequired;
    private String validateRule;
    private String validateMessage;
    private String showInList;
    private String showInForm;
    private String showInDetail;
    private String isFilterable;
    private String isSearchable;

    /** 是否作为成果列表默认排序字段（1/0）；仅 DATE / DATETIME / SELECT 可开启 */
    private String isDefaultSort;

    /** 默认排序方向：ASC / DESC */
    private String defaultSortDir;

    private Long listWidth;
    private Long sortNo;
    private String placeholder;
    private String defaultValue;
    private String optionsSource;
    private String dictCode;
    private String isSensitive;
    private String status;
    private String isSystem;

    /** 1=由数据同步维护（定义锁定 + 值只读），0=平台自建（可编辑） */
    private String sourceType;

    /** 所属同步配置 */
    private Long syncConfigId;

    /** 派生标记：是否受数据同步锁定（前端据此禁用编辑入口、表单只读） */
    private boolean syncLocked;

    private String createTime;
    private String updateTime;

    /**
     * 由实体构造响应。
     *
     * @param e 实体
     * @return 响应对象；入参为 null 时返回 null
     */
    public static ResultFieldDefResponse from(ResultFieldDef e) {
        if (e == null) {
            return null;
        }
        ResultFieldDefResponse r = new ResultFieldDefResponse();
        r.id = e.getId();
        r.categoryId = e.getCategoryId();
        r.fieldKey = e.getFieldKey();
        r.fieldName = e.getFieldName();
        r.fieldType = e.getFieldType();
        r.fieldTypeLabel = FieldTypeEnum.isValid(e.getFieldType())
                ? FieldTypeEnum.of(e.getFieldType()).getLabel() : e.getFieldType();
        r.isRequired = e.getIsRequired();
        r.validateRule = e.getValidateRule();
        r.validateMessage = e.getValidateMessage();
        r.showInList = e.getShowInList();
        r.showInForm = e.getShowInForm();
        r.showInDetail = e.getShowInDetail();
        r.isFilterable = e.getIsFilterable();
        r.isSearchable = e.getIsSearchable();
        r.isDefaultSort = e.getIsDefaultSort();
        r.defaultSortDir = e.getDefaultSortDir();
        r.listWidth = e.getListWidth();
        r.sortNo = e.getSortNo();
        r.placeholder = e.getPlaceholder();
        r.defaultValue = e.getDefaultValue();
        r.optionsSource = e.getOptionsSource();
        r.dictCode = e.getDictCode();
        r.isSensitive = e.getIsSensitive();
        r.status = e.getStatus();
        r.isSystem = e.getIsSystem();
        r.sourceType = e.getSourceType();
        r.syncConfigId = e.getSyncConfigId();
        r.syncLocked = "1".equals(e.getSourceType());
        r.createTime = e.getCreateTime();
        r.updateTime = e.getUpdateTime();
        return r;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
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

    public String getFieldTypeLabel() {
        return fieldTypeLabel;
    }

    public void setFieldTypeLabel(String fieldTypeLabel) {
        this.fieldTypeLabel = fieldTypeLabel;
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

    public boolean isSyncLocked() {
        return syncLocked;
    }

    public void setSyncLocked(boolean syncLocked) {
        this.syncLocked = syncLocked;
    }

    public String getCreateTime() {
        return createTime;
    }

    public void setCreateTime(String createTime) {
        this.createTime = createTime;
    }

    public String getUpdateTime() {
        return updateTime;
    }

    public void setUpdateTime(String updateTime) {
        this.updateTime = updateTime;
    }
}
