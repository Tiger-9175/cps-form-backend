package avicit.form.datagovernance.common.base;

import avicit.form.datagovernance.common.ApiResponse;
import avicit.form.datagovernance.common.PageResult;

/**
 * 通用 Controller 抽象基类
 *
 * <p>提供通用 CRUD 端点的默认实现，子类继承后可通过 {@link #service}
 * 调用通用逻辑，也可覆写端点以添加自定义逻辑。</p>
 *
 * <h3>设计说明</h3>
 * <ul>
 *   <li>本类不带 {@code @RestController}，避免被 Spring 扫描为独立 Bean</li>
 *   <li>子类需标注 {@code @RestController} + {@code @RequestMapping} 并指定路径</li>
 *   <li>通用端点方法不带 {@code @GetMapping}，由子类决定是否暴露及具体路径</li>
 *   <li>子类可通过 {@link #service} 访问 Service 层</li>
 * </ul>
 *
 * <h3>使用示例</h3>
 * <pre>{@code
 * @RestController
 * @RequestMapping("/api/form/data-api-config")
 * public class DataApiConfigController
 *         extends BaseController<IDataApiConfigService, DataApiConfig> {
 *
 *     @GetMapping("/page")
 *     public ApiResponse<PageResult<DataApiConfig>> page(
 *             @RequestParam(defaultValue = "1") int pageNum,
 *             @RequestParam(defaultValue = "20") int pageSize) {
 *         return successPage(service.page(pageNum, pageSize));
 *     }
 *
 *     @GetMapping("/{id}")
 *     public ApiResponse<DataApiConfig> get(@PathVariable Long id) {
 *         return success(service.getById(id));
 *     }
 *
 *     @PostMapping
 *     public ApiResponse<?> create(@RequestBody @Valid DataApiConfigCreateRequest req) {
 *         DataApiConfig entity = convert(req);
 *         return service.save(entity) ? ApiResponse.success("创建成功") : ApiResponse.fail("创建失败");
 *     }
 * }
 * }</pre>
 *
 * @param <S> Service 类型（须继承 IService）
 * @param <T> 实体类型
 * @author datagovernance Team
 * @since 2026-07-28
 */
public abstract class BaseController<S extends IService<T>, T> {

    /**
     * 由子类注入的 Service（子类用 @Autowired 注入后赋值）
     */
    protected S service;

    /**
     * 子类注入 Service 时调用此方法赋值
     */
    protected void setService(S service) {
        this.service = service;
    }

    // ==================== 通用响应工具方法 ====================

    /**
     * 成功响应（带数据）
     */
    protected <R> ApiResponse<R> success(R data) {
        return ApiResponse.success(data);
    }

    /**
     * 成功响应（带消息）
     */
    protected ApiResponse<?> success(String message) {
        return ApiResponse.success(message);
    }

    /**
     * 失败响应
     */
    protected <R> ApiResponse<R> fail(String message) {
        return ApiResponse.fail(message);
    }

    /**
     * 分页响应（将 PageResult 转换为 ApiResponse）
     */
    protected <R> ApiResponse<PageResult<R>> successPage(PageResult<R> pageResult) {
        if (pageResult == null) {
            return ApiResponse.fail("查询失败");
        }
        ApiResponse<PageResult<R>> resp = new ApiResponse<>();
        resp.setSuccess(true);
        resp.setData(pageResult);
        resp.setTotal((int) pageResult.getTotal());
        resp.setPageNum(pageResult.getPageNum());
        resp.setPageSize(pageResult.getPageSize());
        resp.setMessage("OK");
        return resp;
    }

    // ==================== 通用 CRUD 默认实现（子类可调用） ====================

    /**
     * 分页查询（子类可在 @GetMapping 中调用此方法）
     */
    protected ApiResponse<PageResult<T>> doPage(int pageNum, int pageSize) {
        return successPage(service.page(pageNum, pageSize));
    }

    /**
     * 列表查询（子类可在 @GetMapping 中调用此方法）
     */
    protected ApiResponse<java.util.List<T>> doList() {
        return success(service.list());
    }

    /**
     * 按主键查询（子类可在 @GetMapping("/{id}") 中调用此方法）
     */
    protected ApiResponse<T> doGetById(Long id) {
        T entity = service.getById(id);
        if (entity == null) {
            return fail("记录不存在");
        }
        return success(entity);
    }

    /**
     * 新增（子类可在 @PostMapping 中调用此方法）
     * <p>成功时返回完整实体（含主键 id），便于前端创建后直接使用；与 AlertRuleController 覆写行为对齐。</p>
     */
    protected ApiResponse<?> doSave(T entity) {
        return service.save(entity) ? success(entity) : fail("创建失败");
    }

    /**
     * 更新（子类可在 @PutMapping 中调用此方法）
     */
    protected ApiResponse<?> doUpdate(T entity) {
        return service.updateById(entity) ? success("更新成功") : fail("更新失败");
    }

    /**
     * 删除（子类可在 @DeleteMapping("/{id}") 中调用此方法）
     */
    protected ApiResponse<?> doRemove(Long id) {
        return service.removeById(id) ? success("删除成功") : fail("删除失败");
    }
}
