package avicit.form.chatbi.entity;

/** 问答审计日志。 */
public class ChatBiQueryLog {

    private Long id;
    private String sessionId;
    private String question;
    private String sqlText;
    private Long durationMs;
    private String status;
    private String errorMsg;
    private String engineMode;
    private String chartType;
    private Integer rowCount;
    private String userId;
    private String userName;
    private String deptId;
    private String clientIp;
    private String hitMode;
    private Double candidateScore;
    private Integer sessionTurn;
    private String createTime;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getSessionId() { return sessionId; }
    public void setSessionId(String sessionId) { this.sessionId = sessionId; }

    public String getQuestion() { return question; }
    public void setQuestion(String question) { this.question = question; }

    public String getSqlText() { return sqlText; }
    public void setSqlText(String sqlText) { this.sqlText = sqlText; }

    public Long getDurationMs() { return durationMs; }
    public void setDurationMs(Long durationMs) { this.durationMs = durationMs; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getErrorMsg() { return errorMsg; }
    public void setErrorMsg(String errorMsg) { this.errorMsg = errorMsg; }

    public String getEngineMode() { return engineMode; }
    public void setEngineMode(String engineMode) { this.engineMode = engineMode; }

    public String getChartType() { return chartType; }
    public void setChartType(String chartType) { this.chartType = chartType; }

    public Integer getRowCount() { return rowCount; }
    public void setRowCount(Integer rowCount) { this.rowCount = rowCount; }

    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }

    public String getUserName() { return userName; }
    public void setUserName(String userName) { this.userName = userName; }

    public String getDeptId() { return deptId; }
    public void setDeptId(String deptId) { this.deptId = deptId; }

    public String getClientIp() { return clientIp; }
    public void setClientIp(String clientIp) { this.clientIp = clientIp; }

    public String getHitMode() { return hitMode; }
    public void setHitMode(String hitMode) { this.hitMode = hitMode; }

    public Double getCandidateScore() { return candidateScore; }
    public void setCandidateScore(Double candidateScore) { this.candidateScore = candidateScore; }

    public Integer getSessionTurn() { return sessionTurn; }
    public void setSessionTurn(Integer sessionTurn) { this.sessionTurn = sessionTurn; }

    public String getCreateTime() { return createTime; }
    public void setCreateTime(String createTime) { this.createTime = createTime; }
}
