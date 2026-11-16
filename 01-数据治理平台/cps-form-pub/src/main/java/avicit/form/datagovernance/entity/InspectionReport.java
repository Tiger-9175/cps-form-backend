package avicit.form.datagovernance.entity;

import java.time.LocalDateTime;

/**
 * 质量巡检报告实体
 * 记录AI生成的巡检报告，包含标题、摘要、评分、详细问题列表
 *
 * @author datagovernance Team
 * @since V3.9.0
 */
public class InspectionReport {

    /** 主键，自增 */
    private Long id;
    /** 报告标题 */
    private String title;
    /** 巡检范围：ALL / QUALITY / SECURITY / GOVERNANCE */
    private String scope;
    /** 报告摘要（AI生成） */
    private String summary;
    /** 报告正文（Markdown格式） */
    private String content;
    /** 综合评分（0-100） */
    private Integer score;
    /** 问题总数 */
    private Integer totalIssues;
    /** 严重问题数 */
    private Integer criticalIssues;
    /** 问题详情（JSON数组：dimension, status, description, suggestion） */
    private String details;
    /** 报告状态：GENERATING / COMPLETED / FAILED */
    private String status;
    /** 生成人 */
    private String createUser;
    /** 生成时间 */
    private LocalDateTime createTime;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getScope() { return scope; }
    public void setScope(String scope) { this.scope = scope; }

    public String getSummary() { return summary; }
    public void setSummary(String summary) { this.summary = summary; }

    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }

    public Integer getScore() { return score; }
    public void setScore(Integer score) { this.score = score; }

    public Integer getTotalIssues() { return totalIssues; }
    public void setTotalIssues(Integer totalIssues) { this.totalIssues = totalIssues; }

    public Integer getCriticalIssues() { return criticalIssues; }
    public void setCriticalIssues(Integer criticalIssues) { this.criticalIssues = criticalIssues; }

    public String getDetails() { return details; }
    public void setDetails(String details) { this.details = details; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getCreateUser() { return createUser; }
    public void setCreateUser(String createUser) { this.createUser = createUser; }

    public LocalDateTime getCreateTime() { return createTime; }
    public void setCreateTime(LocalDateTime createTime) { this.createTime = createTime; }
}
