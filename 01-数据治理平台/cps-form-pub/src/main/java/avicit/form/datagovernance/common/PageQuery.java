package avicit.form.datagovernance.common;

/**
 * 通用分页查询请求参数
 *
 * <p>替代散落的 pageNum/pageSize @RequestParam，统一分页入参规范。
 * Controller 中使用 {@code @ModelAttribute} 绑定 GET 参数。</p>
 *
 * @author datagovernance Team
 */
public class PageQuery {

    private int pageNum = 1;
    private int pageSize = 20;

    public PageQuery() {
    }

    public PageQuery(int pageNum, int pageSize) {
        this.pageNum = pageNum;
        this.pageSize = pageSize;
    }

    /** 偏移量（MyBatis 分页用），由 pageNum * pageSize 计算 */
    public int getOffset() {
        return Math.max((pageNum - 1) * pageSize, 0);
    }

    public int getPageNum() {
        return pageNum;
    }

    public void setPageNum(int pageNum) {
        this.pageNum = Math.max(pageNum, 1);
    }

    public int getPageSize() {
        return pageSize;
    }

    public void setPageSize(int pageSize) {
        this.pageSize = Math.max(pageSize, 1);
    }
}
