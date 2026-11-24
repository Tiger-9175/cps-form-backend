package avicit.form.datagovernance.mdm.service;

import java.util.Map;

/**
 * MDM 仪表盘 Service 接口。
 * <p>
 * 提供主数据域、记录、黄金记录的统计汇总能力。
 * </p>
 *
 * @author OracleTrac Team
 * @since V4.0.0
 */
public interface MdmDashboardService {

    /**
     * 获取 MDM 仪表盘汇总统计。
     *
     * @return 汇总结构 {totalDomains, totalRecords, totalGolden, domainStats:[{domainId, domainCode, domainName, recordCount, goldenCount}]}
     */
    Map<String, Object> getSummary();

    /**
     * 主数据驾驶舱（2026-11-23 新增）。
     *
     * <p>相比 {@link #getSummary()} 只给「域数/记录数/黄金数」，本方法提供
     * 治理视角的完整视图，用于回答「我该干什么」而不只是「现在有多少」：</p>
     * <ul>
     *   <li>overview：总览指标（含黄金率、采集占比、校验失败数）</li>
     *   <li>domainStats：各域健康度（记录数/黄金数/黄金率/校验失败/来源占比/最近更新）</li>
     *   <li>sourceDistribution：手工录入 vs SQL 采集的分布</li>
     *   <li>tagDistribution：各标签下的记录数（复用 DG_ASSET_TAG 的名称与配色）</li>
     *   <li>trend：近 30 天每日新增记录数</li>
     *   <li>sourceViews：采集任务运行状态（最近同步时间/结果/行数/错误）</li>
     * </ul>
     * <p>全部走聚合 SQL，避免逐域查询的 N+1。</p>
     *
     * @return 驾驶舱数据
     */
    Map<String, Object> getCockpit();
}
