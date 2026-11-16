package avicit.form.resultshare.service;

import avicit.form.resultshare.common.base.IService;
import avicit.form.resultshare.dto.ResultCategoryCreateRequest;
import avicit.form.resultshare.dto.ResultCategoryResponse;
import avicit.form.resultshare.dto.ResultCategoryUpdateRequest;
import avicit.form.resultshare.entity.ResultCategory;

import java.util.List;

/**
 * 成果种类（分类树）服务。
 *
 * <p>分类为 3 层扁平存储，树在服务端由 {@code parentId} 关系组装（不依赖 Oracle CONNECT BY）。</p>
 *
 * @author resultshare Team
 * @since 2026-09-23
 */
public interface IResultCategoryService extends IService<ResultCategory> {

    /**
     * 构建分类树（根 -> 子，按 sortNo、id 升序）。
     *
     * @return 根节点列表
     */
    List<ResultCategoryResponse> tree();

    /**
     * 全量平铺列表（不组装树）。
     *
     * @return 列表
     */
    List<ResultCategoryResponse> listAll();

    /**
     * 详情。
     *
     * @param id 主键
     * @return 响应；不存在返回 null
     */
    ResultCategoryResponse detail(Long id);

    /**
     * 新增分类。
     *
     * @param request 请求
     * @return 新主键
     */
    Long create(ResultCategoryCreateRequest request);

    /**
     * 更新分类（不含 categoryCode，编码不可改）。
     *
     * @param id      主键
     * @param request 请求
     * @return 是否成功
     */
    boolean update(Long id, ResultCategoryUpdateRequest request);

    /**
     * 删除分类（守卫：系统预置 / 有子节点 / 有成果 均禁止）。
     *
     * @param id 主键
     * @return 是否成功
     */
    boolean delete(Long id);

    /**
     * 是否存在给定标识的分类。
     *
     * @param categoryCode 标识
     * @param excludeId    需排除的主键（编辑场景，可为 null）
     * @return 存在返回 true
     */
    boolean existsByCode(String categoryCode, Long excludeId);

    /**
     * 查询启用分类。
     *
     * @return 列表
     */
    List<ResultCategory> listEnabled();

    /**
     * 查询启用、且指定"是否可挂成果"的分类。
     *
     * @param canHoldData 1/0
     * @return 列表
     */
    List<ResultCategory> listEnabledByCanHoldData(String canHoldData);

    /**
     * 求某节点及其全部后代的 id（含自身）。用于"选中分类 -> 含子分类成果"的检索。
     *
     * @param rootId 根节点主键
     * @return id 列表
     */
    List<Long> subtreeIds(Long rootId);
}
