package avicit.form.chatbi.dto;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/** 一次问答的完整结果，同时用于同步接口与 SSE result 事件负载。 */
public class ChatBiAskResult implements Serializable {

    private static final long serialVersionUID = 1L;

    private boolean success;
    private String question;
    private String thought;
    private String sql;
    private String finalSql;
    private String chartType;
    private String title;
    private List<String> columns = new ArrayList<>();
    private List<List<Object>> rows = new ArrayList<>();
    private int rowCount;
    private long elapsedMs;
    private String mode;
    private int attempts;
    private String error;
    private String compareLabel;
    private Double prevValue;
    private Double changePct;
    private List<MetricCandidate> candidates = new ArrayList<>();
    private String hitMode;
    private Double candidateScore;
    private String confidenceLevel;
    private Double matchScore;
    private List<String> missingSlots = new ArrayList<>();
    private Integer sessionTurn;

    /** 服务端消息 ID / 会话 ID（持久化后回填，用于反馈与刷新还原）。 */
    private Long messageId;
    /** 本次问题对应的用户消息 ID（重新生成时为 null）。 */
    private Long userMessageId;
    private String conversationId;

    /** 结果可信度：接口地址、取数时间、口径负责人。 */
    private String apiEndpoint;
    private String dataAsOf;
    private String dataOwner;

    /** 分析范围（如“基于：黄俊虎的任务 · 50行”）与分析计划说明。 */
    private String analysisScope;
    private String planNote;
    /** 大模型原始分析计划（JSON），用于透明展示与审计。 */
    private String planJson;
    /** 大模型对计划的置信度（0~1，未返回时为空）。 */
    private Double llmConfidence;
    /** 数据时效/来源表，用于结果可信度展示。 */
    private String dataFreshness;
    private String sourceTable;

    /** 是否命中短 TTL 缓存 / 接口失败回退缓存。 */
    private Boolean fromCache;
    private String cacheNote;

    /** 规则异常提示（数值列偏离均值 2.5 个标准差）。 */
    private String anomalyNote;
    /** 大模型结论摘要（按需生成，不参与取数）。 */
    private String summary;
    /** 指标登记的可切维度（field:中文名,...），用于图表下钻。 */
    private String dimensions;

    /** 本次命中的指标编码；告警规则按编码匹配。 */
    private String metricCode;
    /** 本次命中的指标名称。 */
    private String metricName;
    /** 本次查询触发的阈值告警消息。 */
    private List<String> alertMessages = new ArrayList<>();
    /** 执行时冻结的指标版本，避免回放时随最新版本漂移。 */
    private String activeMetricVersion;

    /** 可信回答卡片：来源/版本/质量/时效/血缘摘要。 */
    private java.util.Map<String, Object> trust = new java.util.LinkedHashMap<>();

    public boolean isSuccess() { return success; }
    public void setSuccess(boolean success) { this.success = success; }

    public String getQuestion() { return question; }
    public void setQuestion(String question) { this.question = question; }

    public String getThought() { return thought; }
    public void setThought(String thought) { this.thought = thought; }

    public String getSql() { return sql; }
    public void setSql(String sql) { this.sql = sql; }

    public String getFinalSql() { return finalSql; }
    public void setFinalSql(String finalSql) { this.finalSql = finalSql; }

    public String getChartType() { return chartType; }
    public void setChartType(String chartType) { this.chartType = chartType; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public List<String> getColumns() { return columns; }
    public void setColumns(List<String> columns) { this.columns = columns; }

    public List<List<Object>> getRows() { return rows; }
    public void setRows(List<List<Object>> rows) { this.rows = rows; }

    public int getRowCount() { return rowCount; }
    public void setRowCount(int rowCount) { this.rowCount = rowCount; }

    public long getElapsedMs() { return elapsedMs; }
    public void setElapsedMs(long elapsedMs) { this.elapsedMs = elapsedMs; }

    public String getMode() { return mode; }
    public void setMode(String mode) { this.mode = mode; }

    public int getAttempts() { return attempts; }
    public void setAttempts(int attempts) { this.attempts = attempts; }

    public String getError() { return error; }
    public void setError(String error) { this.error = error; }

    public String getCompareLabel() { return compareLabel; }
    public void setCompareLabel(String compareLabel) { this.compareLabel = compareLabel; }

    public Double getPrevValue() { return prevValue; }
    public void setPrevValue(Double prevValue) { this.prevValue = prevValue; }

    public Double getChangePct() { return changePct; }
    public void setChangePct(Double changePct) { this.changePct = changePct; }

    public List<MetricCandidate> getCandidates() { return candidates; }
    public void setCandidates(List<MetricCandidate> candidates) { this.candidates = candidates; }

    public String getHitMode() { return hitMode; }
    public void setHitMode(String hitMode) { this.hitMode = hitMode; }

    public Double getCandidateScore() { return candidateScore; }
    public void setCandidateScore(Double candidateScore) { this.candidateScore = candidateScore; }

    public String getConfidenceLevel() { return confidenceLevel; }
    public void setConfidenceLevel(String confidenceLevel) { this.confidenceLevel = confidenceLevel; }

    public Double getMatchScore() { return matchScore; }
    public void setMatchScore(Double matchScore) { this.matchScore = matchScore; }

    public List<String> getMissingSlots() { return missingSlots; }
    public void setMissingSlots(List<String> missingSlots) { this.missingSlots = missingSlots; }

    public Integer getSessionTurn() { return sessionTurn; }
    public void setSessionTurn(Integer sessionTurn) { this.sessionTurn = sessionTurn; }

    public Long getMessageId() { return messageId; }
    public void setMessageId(Long messageId) { this.messageId = messageId; }

    public Long getUserMessageId() { return userMessageId; }
    public void setUserMessageId(Long userMessageId) { this.userMessageId = userMessageId; }

    public String getConversationId() { return conversationId; }
    public void setConversationId(String conversationId) { this.conversationId = conversationId; }

    public String getApiEndpoint() { return apiEndpoint; }
    public void setApiEndpoint(String apiEndpoint) { this.apiEndpoint = apiEndpoint; }

    public String getDataAsOf() { return dataAsOf; }
    public void setDataAsOf(String dataAsOf) { this.dataAsOf = dataAsOf; }

    public String getDataOwner() { return dataOwner; }
    public void setDataOwner(String dataOwner) { this.dataOwner = dataOwner; }

    public String getAnalysisScope() { return analysisScope; }
    public void setAnalysisScope(String analysisScope) { this.analysisScope = analysisScope; }

    public String getPlanNote() { return planNote; }
    public void setPlanNote(String planNote) { this.planNote = planNote; }

    public String getPlanJson() { return planJson; }
    public void setPlanJson(String planJson) { this.planJson = planJson; }

    public Double getLlmConfidence() { return llmConfidence; }
    public void setLlmConfidence(Double llmConfidence) { this.llmConfidence = llmConfidence; }

    public String getDataFreshness() { return dataFreshness; }
    public void setDataFreshness(String dataFreshness) { this.dataFreshness = dataFreshness; }

    public String getSourceTable() { return sourceTable; }
    public void setSourceTable(String sourceTable) { this.sourceTable = sourceTable; }

    public Boolean getFromCache() { return fromCache; }
    public void setFromCache(Boolean fromCache) { this.fromCache = fromCache; }

    public String getCacheNote() { return cacheNote; }
    public void setCacheNote(String cacheNote) { this.cacheNote = cacheNote; }

    public String getAnomalyNote() { return anomalyNote; }
    public void setAnomalyNote(String anomalyNote) { this.anomalyNote = anomalyNote; }

    public String getSummary() { return summary; }
    public void setSummary(String summary) { this.summary = summary; }

    public String getDimensions() { return dimensions; }
    public void setDimensions(String dimensions) { this.dimensions = dimensions; }

    public String getMetricCode() { return metricCode; }
    public void setMetricCode(String metricCode) { this.metricCode = metricCode; }

    public String getMetricName() { return metricName; }
    public void setMetricName(String metricName) { this.metricName = metricName; }

    public List<String> getAlertMessages() { return alertMessages; }
    public void setAlertMessages(List<String> alertMessages) { this.alertMessages = alertMessages; }

    public java.util.Map<String, Object> getTrust() { return trust; }
    public void setTrust(java.util.Map<String, Object> trust) { this.trust = trust; }

    public String getActiveMetricVersion() { return activeMetricVersion; }
    public void setActiveMetricVersion(String activeMetricVersion) {
        this.activeMetricVersion = activeMetricVersion;
    }

    /** 相似指标候选卡片。 */
    public static class MetricCandidate implements Serializable {

        private static final long serialVersionUID = 1L;

        private String metricCode;
        private String metricName;
        private String source;
        private String domain;
        private String unit;
        private String description;
        private String matchedTerm;
        private String sampleQuestion;
        private Double score;

        public String getMetricCode() { return metricCode; }
        public void setMetricCode(String metricCode) { this.metricCode = metricCode; }

        public String getMetricName() { return metricName; }
        public void setMetricName(String metricName) { this.metricName = metricName; }

        public String getSource() { return source; }
        public void setSource(String source) { this.source = source; }

        public String getDomain() { return domain; }
        public void setDomain(String domain) { this.domain = domain; }

        public String getUnit() { return unit; }
        public void setUnit(String unit) { this.unit = unit; }

        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }

        public String getMatchedTerm() { return matchedTerm; }
        public void setMatchedTerm(String matchedTerm) { this.matchedTerm = matchedTerm; }

        public String getSampleQuestion() { return sampleQuestion; }
        public void setSampleQuestion(String sampleQuestion) { this.sampleQuestion = sampleQuestion; }

        public Double getScore() { return score; }
        public void setScore(Double score) { this.score = score; }
    }
}
