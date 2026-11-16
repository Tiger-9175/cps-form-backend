package avicit.form.datagovernance.entity;

/**
 * 数仓分层字典实体 (LABEL_DICT_LAYER_TYPE)
 *
 * <p>供 TableMetaManageView 数仓分层下拉选择维护。</p>
 *
 * @author datagovernance Team
 * @since 2026-08-01
 */
public class LabelDictLayerType {

    private Long id;
    /** 分层编码（ODS/DWD/DWS/DIM/ADS） */
    private String code;
    /** 分层名称 */
    private String name;
    /** 描述 */
    private String description;
    /** 排序号 */
    private Integer sortOrder;
    /** 是否启用 */
    private Integer enabled;
    private String createTime;
    private String updateTime;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public Integer getSortOrder() { return sortOrder; }
    public void setSortOrder(Integer sortOrder) { this.sortOrder = sortOrder; }

    public Integer getEnabled() { return enabled; }
    public void setEnabled(Integer enabled) { this.enabled = enabled; }

    public String getCreateTime() { return createTime; }
    public void setCreateTime(String createTime) { this.createTime = createTime; }

    public String getUpdateTime() { return updateTime; }
    public void setUpdateTime(String updateTime) { this.updateTime = updateTime; }
}
