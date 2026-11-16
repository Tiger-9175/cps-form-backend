package avicit.form.chatbi.dto;

import java.io.Serializable;
import java.util.List;

/** 一轮对话（多轮上下文 + 指标 API 原始数据缓存）。 */
public class ChatTurn implements Serializable {

    private static final long serialVersionUID = 1L;

    private final String question;
    private final String sql;
    private final String title;
    private final List<String> apiColumns;
    private final List<List<Object>> apiRows;
    /** 会话内稳定表标识：指标编码或 __LLM_TABLE__#N。 */
    private final String tableId;

    public ChatTurn(String question, String sql, String title) {
        this(question, sql, title, null, null, null);
    }

    public ChatTurn(String question, String sql, String title,
                    List<String> apiColumns, List<List<Object>> apiRows) {
        this(question, sql, title, apiColumns, apiRows, null);
    }

    public ChatTurn(String question, String sql, String title,
                    List<String> apiColumns, List<List<Object>> apiRows, String tableId) {
        this.question = question;
        this.sql = sql;
        this.title = title;
        this.apiColumns = apiColumns;
        this.apiRows = apiRows;
        this.tableId = tableId;
    }

    public String getQuestion() { return question; }
    public String getSql() { return sql; }
    public String getTitle() { return title; }
    public List<String> getApiColumns() { return apiColumns; }
    public List<List<Object>> getApiRows() { return apiRows; }
    public String getTableId() { return tableId; }
}
