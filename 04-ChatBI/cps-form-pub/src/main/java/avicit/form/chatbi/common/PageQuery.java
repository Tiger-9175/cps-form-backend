package avicit.form.chatbi.common;

/** 分页入参归一化：pageNum >= 1，1 <= pageSize <= maxSize。 */
public class PageQuery {

    private int pageNum = 1;
    private int pageSize = 20;

    public PageQuery() {
    }

    public PageQuery(int pageNum, int pageSize, int maxSize) {
        this.pageNum = pageNum > 0 ? pageNum : 1;
        int size = pageSize > 0 ? pageSize : 20;
        this.pageSize = Math.min(size, maxSize > 0 ? maxSize : 200);
    }

    public int getOffset() {
        return (pageNum - 1) * pageSize;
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
