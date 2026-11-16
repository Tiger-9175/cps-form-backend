package avicit.form.datagovernance.dao;


import avicit.form.datagovernance.entity.WarehouseLayerConfig;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 数仓分层规范配置数据访问接口
 */
@Mapper
public interface WarehouseLayerConfigDao {

    /** 查询所有分层配置（按层级排序） */
    List<WarehouseLayerConfig> findAll();

    /** 按分层编码查询单条配置 */
    WarehouseLayerConfig findByCode(@Param("layerCode") String layerCode);

    /** 按ID查询 */
    WarehouseLayerConfig findById(@Param("id") Long id);

    /** 新增 */
    void insert(WarehouseLayerConfig config);

    /** 更新 */
    void update(WarehouseLayerConfig config);

    /** 删除 */
    void delete(@Param("id") Long id);
}
