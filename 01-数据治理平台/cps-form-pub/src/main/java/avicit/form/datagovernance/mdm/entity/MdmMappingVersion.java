package avicit.form.datagovernance.mdm.entity;

import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * 字段映射版本（DG_MDM_MAPPING_VERSION）。
 *
 * <p><b>为什么需要它</b>：字段映射一变，采集结果必然变，开放接口对外提供的数据也应随之变化。
 * 但此前映射没有版本概念 —— 用户改了映射重新采集后，无法回答「上一版映射采出来的是什么数据」。
 * 本表在每次映射内容发生实际变更时保存一份完整配置，形成可回溯的版本链。</p>
 *
 * <p><b>何时升版</b>：仅当映射集合「真的变了」（字段增删、目标字段改绑、转换表达式改动）才升版；
 * 只是重新保存、内容完全相同则不动版本号，避免产生大量空版本。</p>
 *
 * <p><b>与记录的关系</b>：{@link MdmRecord#getMappingVersion()} 标记该条数据由哪一版映射产生，
 * 配合 {@link MdmRecordVersion#getMappingVersion()} 可实现「按历史版次查数据」。</p>
 *
 * @author datagovernance Team
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public class MdmMappingVersion {

    private Long id;
    /** 来源视图 ID */
    private Long sourceViewId;
    /** 主数据域 ID（冗余，便于按域筛选） */
    private Long domainId;
    /** 版次号，从 1 开始，同一视图内递增 */
    private Integer versionNo;
    /** 该版次的完整字段映射（JSON 数组，含来源字段/目标字段/转换表达式） */
    private String mappingsJson;
    /** 映射字段数量（列表展示用，避免每次都解析 JSON） */
    private Integer mappingCount;
    /** 变更说明，如「新增 2 个映射、删除 1 个」 */
    private String changeDesc;
    private String createBy;
    private String createTime;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getSourceViewId() { return sourceViewId; }
    public void setSourceViewId(Long sourceViewId) { this.sourceViewId = sourceViewId; }

    public Long getDomainId() { return domainId; }
    public void setDomainId(Long domainId) { this.domainId = domainId; }

    public Integer getVersionNo() { return versionNo; }
    public void setVersionNo(Integer versionNo) { this.versionNo = versionNo; }

    public String getMappingsJson() { return mappingsJson; }
    public void setMappingsJson(String mappingsJson) { this.mappingsJson = mappingsJson; }

    public Integer getMappingCount() { return mappingCount; }
    public void setMappingCount(Integer mappingCount) { this.mappingCount = mappingCount; }

    public String getChangeDesc() { return changeDesc; }
    public void setChangeDesc(String changeDesc) { this.changeDesc = changeDesc; }

    public String getCreateBy() { return createBy; }
    public void setCreateBy(String createBy) { this.createBy = createBy; }

    public String getCreateTime() { return createTime; }
    public void setCreateTime(String createTime) { this.createTime = createTime; }
}
