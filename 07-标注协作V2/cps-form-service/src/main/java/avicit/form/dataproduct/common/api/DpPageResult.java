package avicit.form.dataproduct.common.api;

import java.util.List;

/**
 * 数据标注平台 V2 分页信封。
 *
 * @param <T> 行数据类型
 */
public class DpPageResult<T> {

    private List<T> items;
    private long total;
    private int pageNum;
    private int pageSize;

    public static <T> DpPageResult<T> of(List<T> items, long total, int pageNum, int pageSize) {
        DpPageResult<T> result = new DpPageResult<T>();
        result.setItems(items);
        result.setTotal(total);
        result.setPageNum(pageNum);
        result.setPageSize(pageSize);
        return result;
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
