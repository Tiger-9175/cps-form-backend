package avicit.form.datagovernance.dto;

/**
 * SQL脚本血缘导入请求 DTO
 *
 * <p>接收用户粘贴的ETL SQL脚本（INSERT INTO...SELECT...FROM...JOIN...），
 * 用于解析提取源表→目标表的血缘关系。</p>
 */
public class SqlLineageImportRequest {

    /** ETL SQL脚本内容（可含多条以分号分隔的INSERT语句） */
    private String sqlText;

    public String getSqlText() { return sqlText; }
    public void setSqlText(String sqlText) { this.sqlText = sqlText; }
}
