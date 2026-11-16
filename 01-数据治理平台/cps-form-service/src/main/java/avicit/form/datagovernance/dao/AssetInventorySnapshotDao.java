package avicit.form.datagovernance.dao;


import avicit.form.datagovernance.entity.AssetInventorySnapshot;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/**
 * 资产盘点快照数据访问接口 (ASSET_INVENTORY_SNAPSHOT)
 *
 * <p>定时或手动触发的资产盘点快照，记录某时刻资产总览统计（各级别数量、已打标数、
 * 已确权数、平均质量分等）。支持全量查询、按ID查询、查询最新快照、新建快照、分页查询。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-28
 */
@Mapper
public interface AssetInventorySnapshotDao {

    /**
     * 查询所有资产盘点快照
     * @return 快照列表
     */
    List<AssetInventorySnapshot> findAll();

    /**
     * 根据ID查询快照详情
     * @param id 快照ID
     * @return 快照信息
     */
    AssetInventorySnapshot findById(@Param("id") Long id);

    /**
     * 查询最新一条资产盘点快照
     * @return 最新快照信息
     */
    AssetInventorySnapshot findLatest();

    /**
     * 新增资产盘点快照
     * @param params 参数 map，主键通过 selectKey 回写到 params 的 "id" 键
     */
    void insert(Map<String, Object> params);

    /**
     * 分页查询资产盘点快照
     * @param offset 偏移量（null 时不分页）
     * @param pageSize 每页条数
     * @param condition 条件 map
     * @return 快照分页列表
     */
    List<AssetInventorySnapshot> selectPage(@Param("offset") Integer offset,
                                            @Param("pageSize") Integer pageSize,
                                            @Param("condition") Map<String, Object> condition);

    /**
     * 统计符合条件的资产盘点快照总数
     * @param condition 条件 map
     * @return 总记录数
     */
    int selectCount(@Param("condition") Map<String, Object> condition);
}
