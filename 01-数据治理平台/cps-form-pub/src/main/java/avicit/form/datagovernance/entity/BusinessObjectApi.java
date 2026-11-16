package avicit.form.datagovernance.entity;

import avicit.form.datagovernance.entity.BaseEntity;

/**
 * 业务对象-API映射实体 (BUSINESS_OBJECT_API)
 *
 * <p>记录业务对象与数据API的映射关系，标注该API服务于业务对象的用途。
 * 继承 {@link BaseEntity}，自动获得 id/createTime/updateTime/createBy/updateBy 等审计字段。</p>
 *
 * <p><b>字段与数据库列映射</b>：</p>
 * <ul>
 *   <li>businessObjectId ↔ BUSINESS_OBJECT_ID 业务对象ID</li>
 *   <li>apiId ↔ API_ID 数据APIID</li>
 *   <li>apiName ↔ API_NAME API名称</li>
 *   <li>apiPath ↔ API_PATH API路径</li>
 *   <li>businessPurpose ↔ BUSINESS_PURPOSE 业务用途</li>
 * </ul>
 *
 * @author datagovernance Team
 * @since 2026-07-28
 */
public class BusinessObjectApi extends BaseEntity {

    private static final long serialVersionUID = 1L;

    /** 关联业务对象ID（关联 BUSINESS_OBJECT） */
    private Long businessObjectId;
    /** 数据APIID（关联 DATA_API_CONFIG） */
    private Long apiId;
    /** API名称 */
    private String apiName;
    /** API访问路径 */
    private String apiPath;
    /** 业务用途说明 */
    private String businessPurpose;

    public Long getBusinessObjectId() { return businessObjectId; }
    public void setBusinessObjectId(Long businessObjectId) { this.businessObjectId = businessObjectId; }

    public Long getApiId() { return apiId; }
    public void setApiId(Long apiId) { this.apiId = apiId; }

    public String getApiName() { return apiName; }
    public void setApiName(String apiName) { this.apiName = apiName; }

    public String getApiPath() { return apiPath; }
    public void setApiPath(String apiPath) { this.apiPath = apiPath; }

    public String getBusinessPurpose() { return businessPurpose; }
    public void setBusinessPurpose(String businessPurpose) { this.businessPurpose = businessPurpose; }
}
