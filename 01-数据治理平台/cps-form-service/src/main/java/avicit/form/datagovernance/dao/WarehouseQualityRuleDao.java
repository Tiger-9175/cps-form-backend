package avicit.form.datagovernance.dao;


import avicit.form.datagovernance.entity.WarehouseQualityRule;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 数仓分层质量门禁规则数据访问接口
 */
@Mapper
public interface WarehouseQualityRuleDao {

    /** 查询所有质量规则（按分层排序） */
    List<WarehouseQualityRule> findAll();

    /** 按分层查询启用的质量规则 */
    List<WarehouseQualityRule> findEnabledByLayer(@Param("layerCode") String layerCode);

    /** 按ID查询 */
    WarehouseQualityRule findById(@Param("id") Long id);

    /** 新增 */
    void insert(WarehouseQualityRule rule);

    /** 更新 */
    void update(WarehouseQualityRule rule);

    /** 删除 */
    void delete(@Param("id") Long id);
}
