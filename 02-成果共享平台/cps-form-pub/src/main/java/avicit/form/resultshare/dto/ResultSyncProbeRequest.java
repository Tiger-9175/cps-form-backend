package avicit.form.resultshare.dto;

import java.io.Serializable;

/**
 * 源 SQL 探查 / 试运行请求（POST /api/form/result-sync/probe、/preview）。
 */
public class ResultSyncProbeRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 源数据 SQL（仅允许单条 SELECT） */
    private String sourceSql;

    /** 预览行数；仅 /preview 使用，缺省 20，上限 100 */
    private Integer limit;

    public String getSourceSql() {
        return sourceSql;
    }

    public void setSourceSql(String sourceSql) {
        this.sourceSql = sourceSql;
    }

    public Integer getLimit() {
        return limit;
    }

    public void setLimit(Integer limit) {
        this.limit = limit;
    }
}
