package avicit.form.datagovernance.entity;

import avicit.form.datagovernance.entity.BaseEntity;

/**
 * 资产生命周期事件实体 (ASSET_LIFECYCLE_EVENT)
 *
 * <p>记录业务对象生命周期中的关键事件（如创建、分级变更、发布、归档、下线等），
 * 含阶段流转（fromStage→toStage）、数据分层、归档策略等。继承 {@link BaseEntity}，自动获得审计字段。</p>
 *
 * <p><b>字段与数据库列映射</b>：</p>
 * <ul>
 *   <li>businessObjectId ↔ BUSINESS_OBJECT_ID 业务对象ID</li>
 *   <li>eventType ↔ EVENT_TYPE 事件类型</li>
 *   <li>eventTime ↔ EVENT_TIME 事件时间</li>
 *   <li>operatorUserId/Name ↔ OPERATOR_USER_ID/NAME 操作人</li>
 *   <li>fromStage/toStage ↔ FROM_STAGE/TO_STAGE 阶段流转</li>
 *   <li>dataLayer ↔ DATA_LAYER 数据分层</li>
 *   <li>archivePolicy ↔ ARCHIVE_POLICY 归档策略</li>
 * </ul>
 *
 * @author datagovernance Team
 * @since 2026-07-28
 */
public class AssetLifecycleEvent extends BaseEntity {

    private static final long serialVersionUID = 1L;

    /** 关联业务对象ID（关联 BUSINESS_OBJECT） */
    private Long businessObjectId;
    /** 事件类型：create-创建 / classify-分级 / publish-发布 / update-变更 / archive-归档 / offline-下线 */
    private String eventType;
    /** 事件发生时间（yyyy-MM-dd HH:mm:ss） */
    private String eventTime;
    /** 事件描述 */
    private String eventDesc;
    /** 操作人用户ID */
    private Long operatorUserId;
    /** 操作人姓名 */
    private String operatorUserName;
    /** 流转前阶段 */
    private String fromStage;
    /** 流转后阶段 */
    private String toStage;
    /** 数据分层：ods/dwd/dws/ads/dim */
    private String dataLayer;
    /** 归档策略：retain-保留 / compress-压缩 / purge-清除 / transfer-转储 */
    private String archivePolicy;

    public Long getBusinessObjectId() { return businessObjectId; }
    public void setBusinessObjectId(Long businessObjectId) { this.businessObjectId = businessObjectId; }

    public String getEventType() { return eventType; }
    public void setEventType(String eventType) { this.eventType = eventType; }

    public String getEventTime() { return eventTime; }
    public void setEventTime(String eventTime) { this.eventTime = eventTime; }

    public String getEventDesc() { return eventDesc; }
    public void setEventDesc(String eventDesc) { this.eventDesc = eventDesc; }

    public Long getOperatorUserId() { return operatorUserId; }
    public void setOperatorUserId(Long operatorUserId) { this.operatorUserId = operatorUserId; }

    public String getOperatorUserName() { return operatorUserName; }
    public void setOperatorUserName(String operatorUserName) { this.operatorUserName = operatorUserName; }

    public String getFromStage() { return fromStage; }
    public void setFromStage(String fromStage) { this.fromStage = fromStage; }

    public String getToStage() { return toStage; }
    public void setToStage(String toStage) { this.toStage = toStage; }

    public String getDataLayer() { return dataLayer; }
    public void setDataLayer(String dataLayer) { this.dataLayer = dataLayer; }

    public String getArchivePolicy() { return archivePolicy; }
    public void setArchivePolicy(String archivePolicy) { this.archivePolicy = archivePolicy; }
}
