package avicit.form.datagovernance.entity;

import avicit.form.datagovernance.entity.BaseEntity;

/**
 * API 配置实体 (DATA_API_CONFIG)
 *
 * <p>继承 {@link BaseEntity}，复用主键 id 与审计字段（createTime/updateTime），
 * 本类仅保留业务字段。</p>
 *
 * <p><b>字段说明</b>：creator 字段保留在子类（业务字段，表示 API 创建人，
 * 不等同于审计字段 createBy，后者表示记录创建人）。approver/approveTime/publishTime/lastCallTime
 * 均为 API 生命周期业务字段。</p>
 *
 * @author datagovernance Team
 */
public class DataApiConfig extends BaseEntity {

    private static final long serialVersionUID = 1L;

    /** API 名称 */
    private String apiName;
    /** API 路径 */
    private String apiPath;
    /** API 模式（QUERY/PROCEDURE/VIEW） */
    private String apiMode;
    /** 关联表名 */
    private String tableName;
    /** 关联表空间名 */
    private String tablespaceName;
    /** JOIN 配置（JSON） */
    private String joinConfig;
    /** 已选字段（JSON 数组） */
    private String selectedColumns;
    /** 查询参数（JSON） */
    private String queryParams;
    /** 描述 */
    private String description;
    /** 分页大小 */
    private Integer pageSize;
    /** 状态（DRAFT/PENDING/PUBLISHED/DEPRECATED/REJECTED） */
    private String status;
    /** 创建人（业务字段，非审计 createBy） */
    private String creator;
    /** 审批人 */
    private String approver;
    /** 审批时间 */
    private String approveTime;
    /** 发布时间 */
    private String publishTime;
    /** 最近调用时间 */
    private String lastCallTime;
    /** 累计调用次数 */
    private Long totalCalls;
    /** findAllPublished 查询的额外字段 */
    private String httpMethod;

    public String getApiName() { return apiName; }
    public void setApiName(String apiName) { this.apiName = apiName; }

    public String getApiPath() { return apiPath; }
    public void setApiPath(String apiPath) { this.apiPath = apiPath; }

    public String getApiMode() { return apiMode; }
    public void setApiMode(String apiMode) { this.apiMode = apiMode; }

    public String getTableName() { return tableName; }
    public void setTableName(String tableName) { this.tableName = tableName; }

    public String getTablespaceName() { return tablespaceName; }
    public void setTablespaceName(String tablespaceName) { this.tablespaceName = tablespaceName; }

    public String getJoinConfig() { return joinConfig; }
    public void setJoinConfig(String joinConfig) { this.joinConfig = joinConfig; }

    public String getSelectedColumns() { return selectedColumns; }
    public void setSelectedColumns(String selectedColumns) { this.selectedColumns = selectedColumns; }

    public String getQueryParams() { return queryParams; }
    public void setQueryParams(String queryParams) { this.queryParams = queryParams; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public Integer getPageSize() { return pageSize; }
    public void setPageSize(Integer pageSize) { this.pageSize = pageSize; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getCreator() { return creator; }
    public void setCreator(String creator) { this.creator = creator; }

    public String getApprover() { return approver; }
    public void setApprover(String approver) { this.approver = approver; }

    public String getApproveTime() { return approveTime; }
    public void setApproveTime(String approveTime) { this.approveTime = approveTime; }

    public String getPublishTime() { return publishTime; }
    public void setPublishTime(String publishTime) { this.publishTime = publishTime; }

    public String getLastCallTime() { return lastCallTime; }
    public void setLastCallTime(String lastCallTime) { this.lastCallTime = lastCallTime; }

    public Long getTotalCalls() { return totalCalls; }
    public void setTotalCalls(Long totalCalls) { this.totalCalls = totalCalls; }

    public String getHttpMethod() { return httpMethod; }
    public void setHttpMethod(String httpMethod) { this.httpMethod = httpMethod; }
}
