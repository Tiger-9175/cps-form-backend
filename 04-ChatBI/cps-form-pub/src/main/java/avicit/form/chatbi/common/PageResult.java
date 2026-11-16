package avicit.form.chatbi.common;

import java.io.Serializable;
import java.util.Collections;
import java.util.List;

/** 分页结果（与 DG/RS 同名同构）。 */
public class PageResult<T> implements Serializable {

    private static final long serialVersionUID = 1L;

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

    public static <T> PageResult<T> of(List<T> items, long total, int pageNum, int pageSize) {
        return new PageResult<>(items, total, pageNum, pageSize);
    }

    public int getTotalPages() {
        return pageSize <= 0 ? 0 : (int) ((total + pageSize - 1) / pageSize);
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
}
