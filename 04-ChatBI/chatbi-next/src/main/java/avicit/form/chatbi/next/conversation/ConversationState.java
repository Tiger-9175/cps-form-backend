package avicit.form.chatbi.next.conversation;

public class ConversationState {

    private String sessionId;
    private String lastQuestion;
    private String datasetCode;
    private String datasetName;
    private String lastSql;
    private String lastIntent;
    private int turns;

    public String getSessionId() { return sessionId; }
    public void setSessionId(String sessionId) { this.sessionId = sessionId; }

    public String getLastQuestion() { return lastQuestion; }
    public void setLastQuestion(String lastQuestion) { this.lastQuestion = lastQuestion; }

    public String getDatasetCode() { return datasetCode; }
    public void setDatasetCode(String datasetCode) { this.datasetCode = datasetCode; }

    public String getDatasetName() { return datasetName; }
    public void setDatasetName(String datasetName) { this.datasetName = datasetName; }

    public String getLastSql() { return lastSql; }
    public void setLastSql(String lastSql) { this.lastSql = lastSql; }

    public String getLastIntent() { return lastIntent; }
    public void setLastIntent(String lastIntent) { this.lastIntent = lastIntent; }

    public int getTurns() { return turns; }
    public void setTurns(int turns) { this.turns = turns; }
}
