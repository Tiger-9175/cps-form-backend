package avicit.form.resultshare.entity;

import avicit.form.resultshare.entity.BaseEntity;

/**
 * ResultSyncMapping —— 对应表 RS_SYNC_MAPPING（源列 → 成果字段映射）。
 *
 * <p>主键 / 创建时间 / 更新时间 / 创建人 / 更新人 继承自 {@link BaseEntity}。</p>
 *
 * <p>约束要点：</p>
 * <ul>
 *   <li>{@code isPk='1'} 的行只用于生成 {@code RS_RECORD.EXTERNAL_ID}，{@code fieldKey} 可为空；</li>
 *   <li>{@code isPk='0'} 的行必须指定 {@code fieldKey}，且不得指向 ATTACHMENT / 多值类型字段。</li>
 * </ul>
 */
public class ResultSyncMapping extends BaseEntity {

    private static final long serialVersionUID = 1L;

    /** 所属同步配置 */
    private Long configId;

    /** 源结果集中的列名（保存时校验必须命中列解析结果） */
    private String sourceColumn;

    /** 目标字段键；isPk='1' 时可为空 */
    private String fieldKey;

    /** 1=参与生成 EXTERNAL_ID */
    private String isPk;

    /** 冗余列语义：CODE/NAME/YEAR/OWNER/ORG/NONE */
    private String semanticRole;

    private Long sortNo;

    public Long getConfigId() {
        return configId;
    }

    public void setConfigId(Long configId) {
        this.configId = configId;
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
