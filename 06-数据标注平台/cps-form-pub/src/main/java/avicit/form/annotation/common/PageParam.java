package avicit.form.annotation.common;

/**
 * 分页参数归一化：页码从 1 开始，单页上限 100，防止一次性拉全表。
 */
public final class PageParam {

    public static final int MAX_PAGE_SIZE = 100;

    private PageParam() {
    }

    public static int pageNum(Integer pageNum) {
        return pageNum == null || pageNum < 1 ? 1 : pageNum;
    }

    public static int pageSize(Integer pageSize) {
        if (pageSize == null || pageSize < 1) {
            return 10;
        }
        return Math.min(pageSize, MAX_PAGE_SIZE);
    }

    public static int offset(int pageNum, int pageSize) {
        return (pageNum - 1) * pageSize;
    }
}
