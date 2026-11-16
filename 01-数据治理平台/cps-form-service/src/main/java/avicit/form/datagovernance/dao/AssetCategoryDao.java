package avicit.form.datagovernance.dao;


import avicit.form.datagovernance.entity.AssetCategory;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 资产分类目录树数据访问接口
 */
@Mapper
public interface AssetCategoryDao {

    /** 查询所有分类（按 sortOrder 排序） */
    List<AssetCategory> findAll();

    /** 查询所有启用的分类 */
    List<AssetCategory> findAllEnabled();

    /** 按ID查询 */
    AssetCategory findById(@Param("id") Long id);

    /** 按 code 查询 */
    AssetCategory findByCode(@Param("code") String code);

    /** 查询指定父节点下的子节点 */
    List<AssetCategory> findByParentId(@Param("parentId") Long parentId);

    /** 新增 */
    void insert(AssetCategory entity);

    /** 更新 */
    void update(AssetCategory entity);

    /** 删除 */
    void delete(@Param("id") Long id);

    /** 统计子节点数量（用于删除前校验） */
    int countChildren(@Param("parentId") Long parentId);
}
