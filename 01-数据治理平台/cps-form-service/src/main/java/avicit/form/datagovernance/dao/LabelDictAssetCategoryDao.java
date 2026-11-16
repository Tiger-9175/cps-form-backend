package avicit.form.datagovernance.dao;


import avicit.form.datagovernance.entity.LabelDictAssetCategory;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 资产分类字典数据访问接口
 */
@Mapper
public interface LabelDictAssetCategoryDao {

    /** 查询所有启用的资产分类（按 sortOrder 排序） */
    List<LabelDictAssetCategory> findAllEnabled();

    /** 查询所有资产分类（含禁用） */
    List<LabelDictAssetCategory> findAll();

    /** 按 code 查询 */
    LabelDictAssetCategory findByCode(@Param("code") String code);

    /** 新增 */
    void insert(LabelDictAssetCategory entity);

    /** 更新 */
    void update(LabelDictAssetCategory entity);

    /** 删除 */
    void delete(@Param("id") Long id);
}
