package avicit.form.datagovernance.dao;


import avicit.form.datagovernance.entity.AssetTag;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/**
 * 资产标签数据访问接口 (ASSET_TAG)
 *
 * <p>记录数据资产的标签定义，支持树形层级（通过 parentId）与多类型分类
 * （business-业务类 / security-安全类 / domain-领域类 / custom-自定义）。</p>
 *
 * <p>支持全量查询、按类型查询、按ID查询及基本增删改操作。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-28
 */
@Mapper
public interface AssetTagDao {

    /**
     * 查询所有资产标签
     * @return 标签列表
     */
    List<AssetTag> findAll();

    /**
     * 根据标签类型查询标签列表
     * @param tagType 标签类型：business/security/domain/custom
     * @return 标签列表
     */
    List<AssetTag> findByType(@Param("tagType") String tagType);

    /**
     * 根据ID查询资产标签详情
     * @param id 标签ID
     * @return 标签信息
     */
    AssetTag findById(@Param("id") Long id);

    /**
     * 按 ID 批量查询标签（用于详情页标签富化，避免 N+1）
     *
     * @param ids 标签ID列表（非空）
     * @return 标签列表
     */
    List<AssetTag> findByIds(@Param("ids") List<Long> ids);

    /**
     * 新增资产标签
     * @param params 参数 map，主键通过 selectKey 回写到 params 的 "id" 键
     */
    void insert(Map<String, Object> params);

    /**
     * 更新资产标签（仅更新非空字段）
     * @param params 参数 map，必须包含 id
     */
    void update(Map<String, Object> params);

    /**
     * 根据ID删除资产标签
     * @param id 标签ID
     */
    void deleteById(@Param("id") Long id);
}
