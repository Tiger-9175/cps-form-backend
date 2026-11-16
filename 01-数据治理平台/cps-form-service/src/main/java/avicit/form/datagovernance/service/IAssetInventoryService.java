package avicit.form.datagovernance.service;

import avicit.form.datagovernance.common.PageResult;
import avicit.form.datagovernance.dto.AssetInventoryStatsVO;
import avicit.form.datagovernance.entity.AssetInventorySnapshot;

/**
 * 资产盘点 Service 接口
 *
 * <p>定义资产盘点的触发执行、统计概览与盘点快照分页查询契约。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-31
 */
public interface IAssetInventoryService {

    /**
     * 触发一次资产盘点（手动），生成盘点快照并返回
     *
     * @return 本次盘点生成的快照
     */
    AssetInventorySnapshot runInventory();

    /**
     * 获取资产盘点统计概览（实时计算：各级别数量、已打标数、已确权数、平均质量分）
     *
     * @return 盘点统计 VO
     */
    AssetInventoryStatsVO getStats();

    /**
     * 分页查询盘点快照列表
     *
     * @param pageNum  当前页码
     * @param pageSize 每页条数
     * @return 分页结果
     */
    PageResult<AssetInventorySnapshot> getSnapshotList(Integer pageNum, Integer pageSize);
}
