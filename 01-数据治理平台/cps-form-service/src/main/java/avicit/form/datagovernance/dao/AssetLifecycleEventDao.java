package avicit.form.datagovernance.dao;


import avicit.form.datagovernance.entity.AssetLifecycleEvent;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/**
 * 资产生命周期事件数据访问接口 (ASSET_LIFECYCLE_EVENT)
 *
 * <p>记录业务对象生命周期中的关键事件（如创建、分级变更、发布、归档、下线等），
 * 含阶段流转（fromStage→toStage）、数据分层、归档策略等。
 * 支持按业务对象ID查询事件轨迹、新增事件、分页查询。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-28
 */
@Mapper
public interface AssetLifecycleEventDao {

    /**
     * 根据业务对象ID查询其生命周期事件轨迹
     * @param businessObjectId 业务对象ID
     * @return 事件列表（按事件时间正序）
     */
    List<AssetLifecycleEvent> findByBusinessObjectId(@Param("businessObjectId") Long businessObjectId);

    /**
     * 新增资产生命周期事件
     * @param params 参数 map，主键通过 selectKey 回写到 params 的 "id" 键
     */
    void insert(Map<String, Object> params);

    /**
     * 分页查询资产生命周期事件
     * @param offset 偏移量（null 时不分页）
     * @param pageSize 每页条数
     * @param condition 条件 map
     * @return 事件分页列表
     */
    List<AssetLifecycleEvent> selectPage(@Param("offset") Integer offset,
                                         @Param("pageSize") Integer pageSize,
                                         @Param("condition") Map<String, Object> condition);

    /**
     * 统计符合条件的资产生命周期事件总数
     * @param condition 条件 map
     * @return 总记录数
     */
    int selectCount(@Param("condition") Map<String, Object> condition);
}
