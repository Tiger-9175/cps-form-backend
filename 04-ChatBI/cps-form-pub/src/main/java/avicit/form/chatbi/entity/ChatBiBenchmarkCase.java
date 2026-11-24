package avicit.form.chatbi.entity;

/** 统一 Benchmark 用例。 */
public class ChatBiBenchmarkCase {

    private Long id;
    private String question;
    private String category;
    private String difficulty;
    private String expectedMetric;
    private String expectedRows;
    private String expectedColumns;
    private String setupQuestion;
    private String source;
    private String enabled;
    private String owner;
    private String createTime;
    private String updateTime;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getQuestion() { return question; }
    public void setQuestion(String question) { this.question = question; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public String getDifficulty() { return difficulty; }
    public void setDifficulty(String difficulty) { this.difficulty = difficulty; }

    public String getExpectedMetric() { return expectedMetric; }
    public void setExpectedMetric(String expectedMetric) { this.expectedMetric = expectedMetric; }

    public String getExpectedRows() { return expectedRows; }
    public void setExpectedRows(String expectedRows) { this.expectedRows = expectedRows; }

    public String getExpectedColumns() { return expectedColumns; }
    public void setExpectedColumns(String expectedColumns) { this.expectedColumns = expectedColumns; }

    public String getSetupQuestion() { return setupQuestion; }
    public void setSetupQuestion(String setupQuestion) { this.setupQuestion = setupQuestion; }

    public String getSource() { return source; }
    public void setSource(String source) { this.source = source; }

    public String getEnabled() { return enabled; }
    public void setEnabled(String enabled) { this.enabled = enabled; }

    public String getOwner() { return owner; }
    public void setOwner(String owner) { this.owner = owner; }

    public String getCreateTime() { return createTime; }
    public void setCreateTime(String createTime) { this.createTime = createTime; }

    public String getUpdateTime() { return updateTime; }
    public void setUpdateTime(String updateTime) { this.updateTime = updateTime; }
}
