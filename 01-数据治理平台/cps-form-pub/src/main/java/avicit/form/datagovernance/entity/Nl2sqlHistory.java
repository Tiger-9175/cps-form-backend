package avicit.form.datagovernance.entity;

/**
 * NL2SQL 历史记录实体 (NL2SQL_HISTORY)
 *
 * @author datagovernance Team
 */
public class Nl2sqlHistory {

    private Long id;
    private String queryText;
    private String responseText;
    private String tablespaceName;
    private String createTime;
    private String userId;
    private String isFavorite;
    /** 用户自然语言问题（对应 USER_QUESTION 列） */
    private String question;
    /** 生成的 SQL（对应 GENERATED_SQL 列） */
    private String generatedSql;
    /** 执行的 SQL（对应 EXECUTE_SQL 列） */
    private String executedSql;
    /** 结果行数（对应 RESULT_ROWS 列） */
    private Long resultCount;
    /** 执行耗时(ms)（对应 EXECUTE_TIME_MS 列） */
    private Long executionTime;
    /** 执行状态（对应 STATUS 列） */
    private String status;
    /** 错误信息（对应 ERROR_MSG 列） */
    private String errorMessage;
    /** 收藏名称（对应 FAVORITE_NAME 列） */
    private String favoriteName;
    /** AI建表-用户输入（AIHistoryDao.selectList 别名，对应 USER_INPUT 列） */
    private String userInput;
    /** AI建表-生成的DDL（AIHistoryDao.selectList 别名，对应 GENERATED_DDL 列） */
    private String generatedDdl;
    /** AI建表-执行的DDL（AIHistoryDao.selectList 别名，对应 EXECUTED_DDL 列） */
    private String executedDdl;
    /** AI建表-表名（AIHistoryDao.selectList 别名，对应 TABLE_NAME 列） */
    private String tableName;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getQueryText() { return queryText; }
    public void setQueryText(String queryText) { this.queryText = queryText; }

    public String getResponseText() { return responseText; }
    public void setResponseText(String responseText) { this.responseText = responseText; }

    public String getTablespaceName() { return tablespaceName; }
    public void setTablespaceName(String tablespaceName) { this.tablespaceName = tablespaceName; }

    public String getCreateTime() { return createTime; }
    public void setCreateTime(String createTime) { this.createTime = createTime; }

    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }

    public String getIsFavorite() { return isFavorite; }
    public void setIsFavorite(String isFavorite) { this.isFavorite = isFavorite; }

    public String getQuestion() { return question; }
    public void setQuestion(String question) { this.question = question; }

    public String getGeneratedSql() { return generatedSql; }
    public void setGeneratedSql(String generatedSql) { this.generatedSql = generatedSql; }

    public String getExecutedSql() { return executedSql; }
    public void setExecutedSql(String executedSql) { this.executedSql = executedSql; }

    public Long getResultCount() { return resultCount; }
    public void setResultCount(Long resultCount) { this.resultCount = resultCount; }

    public Long getExecutionTime() { return executionTime; }
    public void setExecutionTime(Long executionTime) { this.executionTime = executionTime; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getErrorMessage() { return errorMessage; }
    public void setErrorMessage(String errorMessage) { this.errorMessage = errorMessage; }

    public String getFavoriteName() { return favoriteName; }
    public void setFavoriteName(String favoriteName) { this.favoriteName = favoriteName; }

    public String getUserInput() { return userInput; }
    public void setUserInput(String userInput) { this.userInput = userInput; }

    public String getGeneratedDdl() { return generatedDdl; }
    public void setGeneratedDdl(String generatedDdl) { this.generatedDdl = generatedDdl; }

    public String getExecutedDdl() { return executedDdl; }
    public void setExecutedDdl(String executedDdl) { this.executedDdl = executedDdl; }

    public String getTableName() { return tableName; }
    public void setTableName(String tableName) { this.tableName = tableName; }
}
