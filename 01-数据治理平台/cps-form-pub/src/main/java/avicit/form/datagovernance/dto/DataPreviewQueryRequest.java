package avicit.form.datagovernance.dto;

import javax.validation.constraints.NotBlank;

/**
 * 数据预览 SQL 查询 - 请求 DTO
 *
 * <p>用于 POST /api/form/data-preview/query 端点。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-28
 */
public class DataPreviewQueryRequest {

    /** SQL 语句，必填 */
    @NotBlank
    private String sql;
    /** 返回行数限制，可选 */
    private Integer limit;
    /** 表空间，可选 */
    private String tablespace;

    public String getSql() { return sql; }
    public void setSql(String sql) { this.sql = sql; }

    public Integer getLimit() { return limit; }
    public void setLimit(Integer limit) { this.limit = limit; }

    public String getTablespace() { return tablespace; }
    public void setTablespace(String tablespace) { this.tablespace = tablespace; }
}
