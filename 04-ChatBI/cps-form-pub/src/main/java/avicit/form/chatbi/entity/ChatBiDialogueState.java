package avicit.form.chatbi.entity;

import java.util.Date;

/** 会话级结构化状态：当前指标、时间、筛选、分组和最后意图。 */
public class ChatBiDialogueState {

    private String conversationId;
    private String activeMetricCode;
    private String activeMetricName;
    private String activeMetricVersion;
    private String timeRange;
    private String filtersJson;
    private String groupByJson;
    private String measuresJson;
    private String lastPlanJson;
    private String lastIntent;
    private String lastQuestion;
    private Date updateTime;

    public String getConversationId() { return conversationId; }
    public void setConversationId(String conversationId) { this.conversationId = conversationId; }

    public String getActiveMetricCode() { return activeMetricCode; }
    public void setActiveMetricCode(String activeMetricCode) { this.activeMetricCode = activeMetricCode; }

    public String getActiveMetricName() { return activeMetricName; }
    public void setActiveMetricName(String activeMetricName) { this.activeMetricName = activeMetricName; }

    public String getActiveMetricVersion() { return activeMetricVersion; }
    public void setActiveMetricVersion(String activeMetricVersion) { this.activeMetricVersion = activeMetricVersion; }

    public String getTimeRange() { return timeRange; }
    public void setTimeRange(String timeRange) { this.timeRange = timeRange; }

    public String getFiltersJson() { return filtersJson; }
    public void setFiltersJson(String filtersJson) { this.filtersJson = filtersJson; }

    public String getGroupByJson() { return groupByJson; }
    public void setGroupByJson(String groupByJson) { this.groupByJson = groupByJson; }

    public String getMeasuresJson() { return measuresJson; }
    public void setMeasuresJson(String measuresJson) { this.measuresJson = measuresJson; }

    public String getLastPlanJson() { return lastPlanJson; }
    public void setLastPlanJson(String lastPlanJson) { this.lastPlanJson = lastPlanJson; }

    public String getLastIntent() { return lastIntent; }
    public void setLastIntent(String lastIntent) { this.lastIntent = lastIntent; }

    public String getLastQuestion() { return lastQuestion; }
    public void setLastQuestion(String lastQuestion) { this.lastQuestion = lastQuestion; }

    public Date getUpdateTime() { return updateTime; }
    public void setUpdateTime(Date updateTime) { this.updateTime = updateTime; }
}
