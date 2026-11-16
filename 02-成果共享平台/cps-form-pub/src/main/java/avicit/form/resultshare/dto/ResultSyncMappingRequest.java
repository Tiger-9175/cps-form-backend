package avicit.form.resultshare.dto;

import java.io.Serializable;

/**
 * 单条源列 → 成果字段映射（保存请求的子项）。
 *
 * <p>{@code isPk=true} 时仅参与生成 {@code RS_RECORD.EXTERNAL_ID}，{@code fieldKey} 可为空。</p>
 */
public class ResultSyncMappingRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 源结果集中的列名 */
    private String sourceColumn;

    /** 目标字段键；主键列可为空 */
    private String fieldKey;

    /** 是否主键列 */
    private Boolean isPk;

    /** 冗余列语义：CODE/NAME/YEAR/OWNER/ORG/NONE */
    private String semanticRole;

    private Long sortNo;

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

    public Boolean getIsPk() {
        return isPk;
    }

    public void setIsPk(Boolean isPk) {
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
