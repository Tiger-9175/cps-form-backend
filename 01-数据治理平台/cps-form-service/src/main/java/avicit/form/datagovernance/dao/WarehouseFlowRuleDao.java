package avicit.form.datagovernance.dao;


import avicit.form.datagovernance.entity.WarehouseFlowRule;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 数仓分层流向规则数据访问接口
 */
@Mapper
public interface WarehouseFlowRuleDao {

    /** 查询所有流向规则 */
    List<WarehouseFlowRule> findAll();

    /** 按源层和目标层查询规则 */
    WarehouseFlowRule findByLayers(@Param("sourceLayer") String sourceLayer,
                                   @Param("targetLayer") String targetLayer);

    /** 按ID查询 */
    WarehouseFlowRule findById(@Param("id") Long id);

    /** 新增 */
    void insert(WarehouseFlowRule rule);

    /** 更新 */
    void update(WarehouseFlowRule rule);

    /** 删除 */
    void delete(@Param("id") Long id);
}
