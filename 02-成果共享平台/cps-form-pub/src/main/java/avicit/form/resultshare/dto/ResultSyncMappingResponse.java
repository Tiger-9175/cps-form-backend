package avicit.form.resultshare.dto;

import avicit.form.resultshare.entity.ResultSyncMapping;

import java.io.Serializable;

/**
 * 列映射响应（附带目标字段显示名，便于前端直接渲染映射表格）。
 */
public class ResultSyncMappingResponse implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
    private String sourceColumn;
    private String fieldKey;

    /** 目标字段显示名（字段定义不存在时为 null） */
    private String fieldName;

    /** 目标字段类型码 */
    private String fieldType;

    private String isPk;
    private String semanticRole;
    private Long sortNo;

    /**
     * 由实体构造响应。
     *
     * @param e 映射实体
     * @return 响应；入参为 null 时返回 null
     */
    public static ResultSyncMappingResponse from(ResultSyncMapping e) {
        if (e == null) {
            return null;
        }
        ResultSyncMappingResponse r = new ResultSyncMappingResponse();
        r.id = e.getId();
        r.sourceColumn = e.getSourceColumn();
        r.fieldKey = e.getFieldKey();
        r.isPk = e.getIsPk();
        r.semanticRole = e.getSemanticRole();
        r.sortNo = e.getSortNo();
        return r;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getSourceColumn() {
        return sourceColumn;
    }

    public void setSourceColumn(String sourceColumn) {
        this.sourceColumn = sourceColumn;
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

    public String getIsPk() {
        return isPk;
    }

    public void setIsPk(String isPk) {
        this.isPk = isPk;
    }

    public String getSemanticRole() {
        return semanticRole;
    }

    public void setSemanticRole(String semanticRole) {
        this.semanticRole = semanticRole;
    }

    public Long getSortNo() {
        return sortNo;
    }

    public void setSortNo(Long sortNo) {
        this.sortNo = sortNo;
    }
}
