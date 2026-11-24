package avicit.form.datagovernance.mdm.dao;

import org.apache.ibatis.annotations.Mapper;

import java.util.List;
import java.util.Map;

/**
 * 主数据驾驶舱统计 Dao（2026-11-23）。
 *
 * <p>全部走聚合 SQL 而不是「遍历域逐个查」，避免 N+1。
 * 域数量虽然不大，但每域 4 次查询在数据量大时会明显拖慢首屏。</p>
 *
 * @author datagovernance Team
 */
@Mapper
public interface MdmDashboardDao {

    /**
     * 按域聚合记录统计。
     *
     * @return domainId / recordCount / goldenCount / validationFailed
     *         / collectedCount / manualCount / lastUpdate
     */
    List<Map<String, Object>> countByDomain();

    /**
     * 按数据来源聚合（MANUAL / COLLECT / IMPORT）。
     *
     * @return source / count
     */
    List<Map<String, Object>> countBySource();

    /**
     * 按标签聚合记录数（联 DG_ASSET_TAG 取名称与颜色）。
     *
     * @return tagId / tagName / tagColor / recordCount
     */
    List<Map<String, Object>> countByTag();

    /**
     * 近 N 天每日新增记录数（用于趋势）。
     *
     * @param days 天数
     * @return date(yyyy-MM-dd) / count
     */
    List<Map<String, Object>> countByDay(int days);

    /**
     * 采集来源视图运行状态。
     *
     * @return viewName / domainId / lastSyncTime / lastSyncStatus / lastRowCount
     */
    List<Map<String, Object>> listSourceViewStatus();
}
