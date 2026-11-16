package avicit.form.datagovernance.common;

import java.util.Collections;
import java.util.List;

/**
 * 通用分页查询结果
 *
 * <p>统一封装分页返回数据，包含当前页数据列表、总记录数、分页元信息。
 * 前端解析字段名与之前的 Map 返回格式完全一致。</p>
 *
 * @param <T> 数据实体类型
 * @author datagovernance Team
 */
public class PageResult<T> {

    private List<T> items;
    private long total;
    private int pageNum;
    private int pageSize;

    public PageResult() {
    }

    public PageResult(List<T> items, long total, int pageNum, int pageSize) {
        this.items = items != null ? items : Collections.emptyList();
        this.total = total;
        this.pageNum = pageNum;
        this.pageSize = pageSize;
    }

    public List<T> getItems() {
        return items;
    }

    public void setItems(List<T> items) {
        this.items = items;
    }

    public long getTotal() {
        return total;
    }

    public void setTotal(long total) {
        this.total = total;
    }

    public int getPageNum() {
        return pageNum;
    }

    public void setPageNum(int pageNum) {
        this.pageNum = pageNum;
    }

    public int getPageSize() {
        return pageSize;
    }

    public void setPageSize(int pageSize) {
        this.pageSize = pageSize;
    }

    /** 总页数，由 total / pageSize 向上取整 */
    public int getTotalPages() {
        if (pageSize <= 0) return 0;
        return (int) Math.ceil((double) total / pageSize);
    }

    /** @deprecated 请使用 getItems() */
    public List<T> getList() {
        return items;
    }

    /** @deprecated 请使用 getTotalPages() */
    public int getPages() {
        return getTotalPages();
    }
}
