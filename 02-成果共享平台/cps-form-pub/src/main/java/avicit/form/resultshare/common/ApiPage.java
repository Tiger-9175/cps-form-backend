package avicit.form.resultshare.common;

/**
 * 分页响应封装工具。
 *
 * <p>对齐 02-架构设计 §7.2：分页接口信封层 {@code total/pageNum/pageSize} 与 {@code data} 平级，
 * 且 {@code data} 为 {@link PageResult}（字段名 {@code items}）。</p>
 *
 * @author resultshare Team
 * @since 2026-09-23
 */
public final class ApiPage {

    private ApiPage() {
        // 工具类，禁止实例化
    }

    /**
     * 由 {@link PageResult} 构造信封（信封层同步 total/pageNum/pageSize）。
     *
     * @param pageResult 分页结果
     * @param <T>        元素类型
     * @return 信封
     */
    public static <T> ApiResponse<PageResult<T>> of(PageResult<T> pageResult) {
        if (pageResult == null) {
            return ApiResponse.fail("查询失败");
        }
        ApiResponse<PageResult<T>> resp = new ApiResponse<PageResult<T>>();
        resp.setSuccess(true);
        resp.setData(pageResult);
        resp.setTotal((int) pageResult.getTotal());
        resp.setPageNum(pageResult.getPageNum());
        resp.setPageSize(pageResult.getPageSize());
        resp.setMessage("OK");
        return resp;
    }
}
