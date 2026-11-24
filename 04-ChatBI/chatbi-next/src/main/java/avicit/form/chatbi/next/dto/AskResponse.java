package avicit.form.chatbi.next.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.ArrayList;
import java.util.List;

@JsonInclude(JsonInclude.Include.NON_NULL)
public class AskResponse {

    private boolean success;
    private String question;
    private String resolvedQuestion;
    private String sessionId;
    private boolean inherited;
    private String datasetCode;
    private String datasetName;
    private String sql;
    private String explanation;
    private List<String> columns = new ArrayList<>();
    private List<List<Object>> rows = new ArrayList<>();
    private int rowCount;
    private long elapsedMs;
    private String error;
    private String engine;
    private List<String> guardErrors = new ArrayList<>();
    private boolean repaired;
    private String repairNote;

    public boolean isSuccess() { return success; }
    public void setSuccess(boolean success) { this.success = success; }

    public String getQuestion() { return question; }
    public void setQuestion(String question) { this.question = question; }

    public String getResolvedQuestion() { return resolvedQuestion; }
    public void setResolvedQuestion(String resolvedQuestion) { this.resolvedQuestion = resolvedQuestion; }

    public String getSessionId() { return sessionId; }
    public void setSessionId(String sessionId) { this.sessionId = sessionId; }

    public boolean isInherited() { return inherited; }
    public void setInherited(boolean inherited) { this.inherited = inherited; }

    public String getDatasetCode() { return datasetCode; }
    public void setDatasetCode(String datasetCode) { this.datasetCode = datasetCode; }

    public String getDatasetName() { return datasetName; }
    public void setDatasetName(String datasetName) { this.datasetName = datasetName; }

    public String getSql() { return sql; }
    public void setSql(String sql) { this.sql = sql; }

    public String getExplanation() { return explanation; }
    public void setExplanation(String explanation) { this.explanation = explanation; }

    public List<String> getColumns() { return columns; }
    public void setColumns(List<String> columns) { this.columns = columns; }

    public List<List<Object>> getRows() { return rows; }
    public void setRows(List<List<Object>> rows) { this.rows = rows; }

    public int getRowCount() { return rowCount; }
    public void setRowCount(int rowCount) { this.rowCount = rowCount; }

    public long getElapsedMs() { return elapsedMs; }
    public void setElapsedMs(long elapsedMs) { this.elapsedMs = elapsedMs; }

    public String getError() { return error; }
    public void setError(String error) { this.error = error; }

    public List<String> getGuardErrors() { return guardErrors; }
    public void setGuardErrors(List<String> guardErrors) { this.guardErrors = guardErrors; }

    public String getEngine() { return engine; }
    public void setEngine(String engine) { this.engine = engine; }

    public boolean isRepaired() { return repaired; }
    public void setRepaired(boolean repaired) { this.repaired = repaired; }

    public String getRepairNote() { return repairNote; }
    public void setRepairNote(String repairNote) { this.repairNote = repairNote; }
}
