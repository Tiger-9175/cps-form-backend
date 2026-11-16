package avicit.form.datagovernance.entity;

/**
 * L2 整改工单实体 (QUALITY_FIX_ORDER)
 *
 * <p>对应方案「四级整改」中的 <b>L2 工单派发</b>：需要业务语义判断的问题
 * （空值率是否可接受、唯一性冲突如何取舍、值域越界怎么改）派单给责任部门，
 * 由业务反馈整改结果，平台复检后闭环。</p>
 *
 * <p><b>三铁律之三的落点</b>：凡需业务语义判断的，一律派工单，
 * 系统只判断"异常"，不替业务决定"怎么改"。</p>
 *
 * @author datagovernance Team
 * @since 2026-09-11
 */
public class QualityFixOrder {

    /** 主键 */
    private Long id;
    /** 来源问题 ID */
    private Long issueId;
    /** 问题族编号 */
    private String issueGroupId;
    /** 工单标题 */
    private String title;
    /** 所属库 */
    private String tableOwner;
    /** 表名 */
    private String tableName;
    /** 字段名 */
    private String columnName;
    /** 问题类型 */
    private String issueType;
    /** 整改模式 */
    private String fixMode;
    /** 责任部门 */
    private String assigneeDept;
    /** 责任人 */
    private String assignee;
    /** 派单来源：BUSINESS_META / ASSET_OWNERSHIP / OWNER_MAP / MANUAL / UNASSIGNED */
    private String assignSource;
    /** 状态：ASSIGNED / FEEDBACK / VERIFYING / CLOSED / CANCELLED */
    private String status;
    /** 整改期限 */
    private String dueDate;
    /** 整改反馈 */
    private String feedback;
    /** 反馈人 */
    private String feedbackBy;
    /** 反馈时间 */
    private String feedbackTime;
    /** 复检结果 */
    private String verifyResult;
    /** 复检人 */
    private String verifyBy;
    /** 复检时间 */
    private String verifyTime;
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
    /** 关键字（标题/表名） */
    private String keyword;
    /** 是否超期筛选：OVERDUE */
    private String dueFilter;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getIssueId() { return issueId; }
    public void setIssueId(Long issueId) { this.issueId = issueId; }

    public String getIssueGroupId() { return issueGroupId; }
    public void setIssueGroupId(String issueGroupId) { this.issueGroupId = issueGroupId; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getTableOwner() { return tableOwner; }
    public void setTableOwner(String tableOwner) { this.tableOwner = tableOwner; }

    public String getTableName() { return tableName; }
    public void setTableName(String tableName) { this.tableName = tableName; }

    public String getColumnName() { return columnName; }
    public void setColumnName(String columnName) { this.columnName = columnName; }

    public String getIssueType() { return issueType; }
    public void setIssueType(String issueType) { this.issueType = issueType; }

    public String getFixMode() { return fixMode; }
    public void setFixMode(String fixMode) { this.fixMode = fixMode; }

    public String getAssigneeDept() { return assigneeDept; }
    public void setAssigneeDept(String assigneeDept) { this.assigneeDept = assigneeDept; }

    public String getAssignee() { return assignee; }
    public void setAssignee(String assignee) { this.assignee = assignee; }

    public String getAssignSource() { return assignSource; }
    public void setAssignSource(String assignSource) { this.assignSource = assignSource; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getDueDate() { return dueDate; }
    public void setDueDate(String dueDate) { this.dueDate = dueDate; }

    public String getFeedback() { return feedback; }
    public void setFeedback(String feedback) { this.feedback = feedback; }

    public String getFeedbackBy() { return feedbackBy; }
    public void setFeedbackBy(String feedbackBy) { this.feedbackBy = feedbackBy; }

    public String getFeedbackTime() { return feedbackTime; }
    public void setFeedbackTime(String feedbackTime) { this.feedbackTime = feedbackTime; }

    public String getVerifyResult() { return verifyResult; }
    public void setVerifyResult(String verifyResult) { this.verifyResult = verifyResult; }

    public String getVerifyBy() { return verifyBy; }
    public void setVerifyBy(String verifyBy) { this.verifyBy = verifyBy; }

    public String getVerifyTime() { return verifyTime; }
    public void setVerifyTime(String verifyTime) { this.verifyTime = verifyTime; }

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

    public String getDueFilter() { return dueFilter; }
    public void setDueFilter(String dueFilter) { this.dueFilter = dueFilter; }
}
