package avicit.form.datagovernance.dao;


import avicit.form.datagovernance.entity.LabelDictLayerType;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 数仓分层字典数据访问接口
 */
@Mapper
public interface LabelDictLayerTypeDao {

    /** 查询所有启用的分层（按 sortOrder 排序） */
    List<LabelDictLayerType> findAllEnabled();

    /** 查询所有分层（含禁用） */
    List<LabelDictLayerType> findAll();

    /** 按 code 查询 */
    LabelDictLayerType findByCode(@Param("code") String code);

    /** 新增 */
    void insert(LabelDictLayerType entity);

    /** 更新 */
    void update(LabelDictLayerType entity);

    /** 删除 */
    void delete(@Param("id") Long id);
}
