package avicit.form.annotation.common;

import java.util.Collections;
import java.util.List;

/**
 * 通用分页结果 —— 字段名与宿主一致（{@code items}，不是 list/records）。
 *
 * @param <T> 行类型
 */
public class PageResult<T> {

    private List<T> items;
    private long total;
    private int pageNum;
    private int pageSize;

    public PageResult() {
    }

    public PageResult(List<T> items, long total, int pageNum, int pageSize) {
        this.items = items == null ? Collections.<T>emptyList() : items;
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

    /** 总页数，供前端分页器直接使用 */
    public int getTotalPages() {
        return pageSize <= 0 ? 0 : (int) Math.ceil((double) total / pageSize);
    }
}
