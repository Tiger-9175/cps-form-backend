package avicit.form.resultshare.dto;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * 对外开放接口 —— 成果清单响应体。
 *
 * @author resultshare Team
 * @since 2026-11-03
 */
public class OpenResultList implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 总行数（= rows.size()，单独给出便于调用方先判断体量） */
    private long total;

    /** 数据生成时间 */
    private String generatedAt;

    /** 本次查询的类型编码；未指定时为空表示"全部类型" */
    private String categoryCode;

    private List<OpenResultItem> rows = new ArrayList<OpenResultItem>();

    public long getTotal() {
        return total;
    }

    public void setTotal(long total) {
        this.total = total;
    }

    public String getGeneratedAt() {
        return generatedAt;
    }

    public void setGeneratedAt(String generatedAt) {
        this.generatedAt = generatedAt;
    }

    public String getCategoryCode() {
        return categoryCode;
    }

    public void setCategoryCode(String categoryCode) {
        this.categoryCode = categoryCode;
    }

    public List<OpenResultItem> getRows() {
        return rows;
    }

    public void setRows(List<OpenResultItem> rows) {
        this.rows = rows;
    }
}
