package avicit.form.datagovernance.entity;

/**
 * API 停用候选项实体 (getDeprecationCandidates 查询结果)
 *
 * @author datagovernance Team
 */
public class DeprecationCandidate {

    private Long id;
    private String apiName;
    private String apiPath;
    private Long totalCalls;
    private String lastCallTime;
    private String createTime;
    private String publishTime;
    private String creator;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getApiName() { return apiName; }
    public void setApiName(String apiName) { this.apiName = apiName; }

    public String getApiPath() { return apiPath; }
    public void setApiPath(String apiPath) { this.apiPath = apiPath; }

    public Long getTotalCalls() { return totalCalls; }
    public void setTotalCalls(Long totalCalls) { this.totalCalls = totalCalls; }

    public String getLastCallTime() { return lastCallTime; }
    public void setLastCallTime(String lastCallTime) { this.lastCallTime = lastCallTime; }

    public String getCreateTime() { return createTime; }
    public void setCreateTime(String createTime) { this.createTime = createTime; }

    public String getPublishTime() { return publishTime; }
    public void setPublishTime(String publishTime) { this.publishTime = publishTime; }

    public String getCreator() { return creator; }
    public void setCreator(String creator) { this.creator = creator; }
}
