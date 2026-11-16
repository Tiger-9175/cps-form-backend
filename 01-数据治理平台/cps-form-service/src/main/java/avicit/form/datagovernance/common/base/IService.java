package avicit.form.datagovernance.common.base;

import avicit.form.datagovernance.common.PageResult;

import java.util.List;

/**
 * 通用 Service 接口
 *
 * <p>定义业务层通用 CRUD 契约，子接口可扩展自定义业务方法。
 * 配合 {@link BaseServiceImpl} 实现通用逻辑复用。</p>
 *
 * <h3>使用示例</h3>
 * <pre>{@code
 * public interface IDataApiConfigService extends IService<DataApiConfig> {
 *     // 自定义业务方法
 *     boolean publish(Long id);
 *     boolean deprecate(Long id);
 *     PageResult<DataApiConfig> pageByCondition(String status, String keyword, int pageNum, int pageSize);
 * }
 * }</pre>
 *
 * @param <T> 实体类型
 * @author datagovernance Team
 * @since 2026-07-28
 */
public interface IService<T> {

    /**
     * 保存一条记录
     *
     * @param entity 实体对象
     * @return 是否成功
     */
    boolean save(T entity);

    /**
     * 按主键更新
     *
     * @param entity 实体对象（需含 id）
     * @return 是否成功
     */
    boolean updateById(T entity);

    /**
     * 按主键删除
     *
     * @param id 主键
     * @return 是否成功
     */
    boolean removeById(Long id);

    /**
     * 按主键查询
     *
     * @param id 主键
     * @return 实体对象，不存在时返回 null
     */
    T getById(Long id);

    /**
     * 全量查询
     *
     * @return 实体列表
     */
    List<T> list();

    /**
     * 分页查询
     *
     * @param pageNum  页码（从 1 开始）
     * @param pageSize 每页条数
     * @return 分页结果
     */
    PageResult<T> page(int pageNum, int pageSize);
}
