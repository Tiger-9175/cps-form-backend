package avicit.form.chatbi.next.dto;

import java.util.ArrayList;
import java.util.List;

public class QueryResult {

    private List<String> columns = new ArrayList<>();
    private List<List<Object>> rows = new ArrayList<>();
    private int rowCount;
    private long elapsedMs;

    public List<String> getColumns() { return columns; }
    public void setColumns(List<String> columns) { this.columns = columns; }

    public List<List<Object>> getRows() { return rows; }
    public void setRows(List<List<Object>> rows) { this.rows = rows; }

    public int getRowCount() { return rowCount; }
    public void setRowCount(int rowCount) { this.rowCount = rowCount; }

    public long getElapsedMs() { return elapsedMs; }
    public void setElapsedMs(long elapsedMs) { this.elapsedMs = elapsedMs; }
}
