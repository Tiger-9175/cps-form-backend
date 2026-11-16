package avicit.form.datagovernance.dto;

import javax.validation.constraints.NotNull;

/**
 * 数据API配置 - 新增请求 DTO
 *
 * <p>不含 id/createTime/updateTime 等审计字段（由系统自动填充）。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-28
 */
public class DataApiConfigCreateRequest {

    /** API名称 */
    @NotNull
    private String apiName;

    /** API路径 */
    @NotNull
    private String apiPath;

    /** 状态:PENDING/APPROVED/PUBLISHED/REJECTED/DEPRECATED */
    private String status;

    /** 创建人 */
    @NotNull
    private String creatorName;

    /** 调用总数 */
    private Long totalCalls;

    /** 最后调用时间 */
    private String lastCallTime;

    /** 请求方法:GET/POST */
    private String method;

    /** 分类 */
    private String category;

    /** 描述 */
    private String description;

    /** 关联表名 */
    @NotNull
    private String tableName;

    /** 表空间 */
    @NotNull
    private String tablespaceName;

    /** API模式:VIEW/QUERY */
    private String apiMode;

    /** 默认分页大小 */
    private Integer pageSize;

    /** JOIN配置JSON */
    private String joinConfig;

    /** 已选字段JSON */
    private String selectedColumns;

    /** 查询参数JSON */
    private String queryParams;

    public String getApiName() { return apiName; }
    public void setApiName(String apiName) { this.apiName = apiName; }

    public String getApiPath() { return apiPath; }
    public void setApiPath(String apiPath) { this.apiPath = apiPath; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getCreatorName() { return creatorName; }
    public void setCreatorName(String creatorName) { this.creatorName = creatorName; }

    public Long getTotalCalls() { return totalCalls; }
    public void setTotalCalls(Long totalCalls) { this.totalCalls = totalCalls; }

    public String getLastCallTime() { return lastCallTime; }
    public void setLastCallTime(String lastCallTime) { this.lastCallTime = lastCallTime; }

    public String getMethod() { return method; }
    public void setMethod(String method) { this.method = method; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getTableName() { return tableName; }
    public void setTableName(String tableName) { this.tableName = tableName; }

    public String getTablespaceName() { return tablespaceName; }
    public void setTablespaceName(String tablespaceName) { this.tablespaceName = tablespaceName; }

    public String getApiMode() { return apiMode; }
    public void setApiMode(String apiMode) { this.apiMode = apiMode; }

    public Integer getPageSize() { return pageSize; }
    public void setPageSize(Integer pageSize) { this.pageSize = pageSize; }

    public String getJoinConfig() { return joinConfig; }
    public void setJoinConfig(String joinConfig) { this.joinConfig = joinConfig; }

    public String getSelectedColumns() { return selectedColumns; }
    public void setSelectedColumns(String selectedColumns) { this.selectedColumns = selectedColumns; }

    public String getQueryParams() { return queryParams; }
    public void setQueryParams(String queryParams) { this.queryParams = queryParams; }

}