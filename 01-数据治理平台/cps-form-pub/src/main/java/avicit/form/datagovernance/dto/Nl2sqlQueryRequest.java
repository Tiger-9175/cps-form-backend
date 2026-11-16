package avicit.form.datagovernance.dto;

import javax.validation.constraints.NotBlank;

/**
 * 自然语言转 SQL 查询 - 请求 DTO
 *
 * <p>用于 POST /api/form/nl2sql/query 与 POST /api/form/nl2sql/ask 端点。</p>
 *
 * <p>注意：Service 层 executeQuery 仍接收 Map，Controller 内将本 DTO 转为 Map 透传。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-28
 */
public class Nl2sqlQueryRequest {

    /** 自然语言查询问题，必填 */
    @NotBlank
    private String question;
    /** 数据源标识，可选 */
    private String dataSource;
    /** 返回结果数量上限，可选 */
    private Integer topK;
    /** 是否使用缓存，可选 */
    private Boolean useCache;

    public String getQuestion() { return question; }
    public void setQuestion(String question) { this.question = question; }

    public String getDataSource() { return dataSource; }
    public void setDataSource(String dataSource) { this.dataSource = dataSource; }

    public Integer getTopK() { return topK; }
    public void setTopK(Integer topK) { this.topK = topK; }

    public Boolean getUseCache() { return useCache; }
    public void setUseCache(Boolean useCache) { this.useCache = useCache; }
}
