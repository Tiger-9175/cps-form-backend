package avicit.form.datagovernance.entity;

/**
 * L1 整改脚本实体 (QUALITY_FIX_SCRIPT)
 *
 * <p>对应方案「四级整改」中的 <b>L1 脚本待审</b>：涉及 DDL 结构变更的问题
 * （建索引 / 建外键 / 改类型）由平台生成脚本，经 DBA 审批后执行。</p>
 *
 * <p><b>三铁律之二的落点</b>：凡 DDL 结构变更，一律生成脚本 + 人工审批，
 * 不自动执行——锁表不可逆，必须 DBA 把关。</p>
 *
 * @author datagovernance Team
 * @since 2026-09-11
 */
public class QualityFixScript {

    /** 主键 */
    private Long id;
    /** 来源问题 ID */
    private Long issueId;
    /** 问题族编号 */
    private String issueGroupId;
    /** 脚本类型：CREATE_INDEX / ADD_CONSTRAINT / MODIFY_TYPE / OTHER */
    private String scriptType;
    /** 所属库 */
    private String tableOwner;
    /** 表名 */
    private String tableName;
    /** 字段名 */
    private String columnName;
    /** DDL 脚本内容 */
    private String scriptContent;
    /** 风险等级：LOW / MEDIUM / HIGH */
    private String riskLevel;
    /** 状态：PENDING / APPROVED / REJECTED / EXECUTED / FAILED */
    private String status;
    /** 审批人 */
    private String approver;
    /** 审批时间 */
    private String approveTime;
    /** 审批意见 */
    private String approveRemark;
    /** 执行人 */
    private String executor;
    /** 执行时间 */
    private String executeTime;
    /** 执行结果 */
    private String executeResult;
    /** 创建人 */
    private String createBy;
    /** 创建时间 */
    private String createTime;
    /** 更新时间 */
    private String updateTime;

    // ========== 查询参数字段（非持久化） ==========
    /** 页码 */
    private Integer pageNum;
    /** 每页条数 */
    private Integer pageSize;
    /** 关键字（表名/字段名） */
    private String keyword;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getIssueId() { return issueId; }
    public void setIssueId(Long issueId) { this.issueId = issueId; }

    public String getIssueGroupId() { return issueGroupId; }
    public void setIssueGroupId(String issueGroupId) { this.issueGroupId = issueGroupId; }

    public String getScriptType() { return scriptType; }
    public void setScriptType(String scriptType) { this.scriptType = scriptType; }

    public String getTableOwner() { return tableOwner; }
    public void setTableOwner(String tableOwner) { this.tableOwner = tableOwner; }

    public String getTableName() { return tableName; }
    public void setTableName(String tableName) { this.tableName = tableName; }

    public String getColumnName() { return columnName; }
    public void setColumnName(String columnName) { this.columnName = columnName; }

    public String getScriptContent() { return scriptContent; }
    public void setScriptContent(String scriptContent) { this.scriptContent = scriptContent; }

    public String getRiskLevel() { return riskLevel; }
    public void setRiskLevel(String riskLevel) { this.riskLevel = riskLevel; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getApprover() { return approver; }
    public void setApprover(String approver) { this.approver = approver; }

    public String getApproveTime() { return approveTime; }
    public void setApproveTime(String approveTime) { this.approveTime = approveTime; }

    public String getApproveRemark() { return approveRemark; }
    public void setApproveRemark(String approveRemark) { this.approveRemark = approveRemark; }

    public String getExecutor() { return executor; }
    public void setExecutor(String executor) { this.executor = executor; }

    public String getExecuteTime() { return executeTime; }
    public void setExecuteTime(String executeTime) { this.executeTime = executeTime; }

    public String getExecuteResult() { return executeResult; }
    public void setExecuteResult(String executeResult) { this.executeResult = executeResult; }

    public String getCreateBy() { return createBy; }
    public void setCreateBy(String createBy) { this.createBy = createBy; }

    public String getCreateTime() { return createTime; }
    public void setCreateTime(String createTime) { this.createTime = createTime; }

    public String getUpdateTime() { return updateTime; }
    public void setUpdateTime(String updateTime) { this.updateTime = updateTime; }

    public Integer getPageNum() { return pageNum; }
    public void setPageNum(Integer pageNum) { this.pageNum = pageNum; }

    public Integer getPageSize() { return pageSize; }
    public void setPageSize(Integer pageSize) { this.pageSize = pageSize; }

    public String getKeyword() { return keyword; }
    public void setKeyword(String keyword) { this.keyword = keyword; }
}
