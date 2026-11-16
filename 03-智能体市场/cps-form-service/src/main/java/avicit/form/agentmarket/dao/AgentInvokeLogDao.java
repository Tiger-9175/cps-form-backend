package avicit.form.agentmarket.dao;

import avicit.form.agentmarket.entity.AgentInvokeLog;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/**
 * 智能体调用日志 DAO（对应表 DG_AGENT_INVOKE_LOG）
 *
 * <p>写入侧只做单条 insert（埋点，失败不影响主流程）；读取侧面向「用量看板」。</p>
 *
 * <p>统计方法统一接收 params（Map），键约定：</p>
 * <ul>
 *   <li>{@code startDate} / {@code endDate}：yyyy-MM-dd，含首含尾</li>
 *   <li>{@code agentId}：Long，可空</li>
 *   <li>{@code channel}：CHAT / BLOCKING / IFRAME，可空</li>
 *   <li>{@code status}：SUCCESS / FAIL，可空</li>
 *   <li>{@code excludeIframe}：Boolean，true 表示剔除 IFRAME 打开事件（对话口径）</li>
 *   <li>{@code offset} / {@code limit}：分页与 TopN</li>
 * </ul>
 *
 * @author agentmarket Team
 * @since 2026-10-25
 */
@Mapper
public interface AgentInvokeLogDao {

    /** 新增一条调用日志（使用序列 SEQ_DG_AGENT_INVOKE_LOG） */
    int insert(AgentInvokeLog log);

    /** 概览：总调用、成功、失败、均值、P50、P95、活跃用户数、智能体数 */
    Map<String, Object> overview(Map<String, Object> params);

    /** IFRAME 打开次数（不参与对话成功率） */
    long iframeCount(Map<String, Object> params);

    /** 按天趋势：day / total / success / fail / avgCostMs / p95CostMs */
    List<Map<String, Object>> dailyTrend(Map<String, Object> params);

    /** 智能体健康分原始指标：调用量、成功率、P95、用户数、评分与评价数 */
    List<Map<String, Object>> agentHealth(Map<String, Object> params);

    /** Top 用户：userId / userName / total / success / fail / lastUse */
    List<Map<String, Object>> topUsers(Map<String, Object> params);

    /** 单位维度：deptId / deptName / total / success / fail / avgCostMs / userCount / agentCount */
    List<Map<String, Object>> byDept(Map<String, Object> params);

    /** 时段热力图：weekday(0=周一) / hour(0-23) / total */
    List<Map<String, Object>> heatmap(Map<String, Object> params);

    /** 渠道分布：channel / total / fail / avgCostMs（不剔除 IFRAME） */
    List<Map<String, Object>> channelDist(Map<String, Object> params);

    /** 失败归因：category / count */
    List<Map<String, Object>> failCategories(Map<String, Object> params);

    /** 时段分布：hour / total */
    List<Map<String, Object>> hourlyDist(Map<String, Object> params);

    /** 明细分页（params 需含 offset / limit） */
    List<Map<String, Object>> records(Map<String, Object> params);

    /** 明细总数 */
    int countRecords(Map<String, Object> params);

    /** 导出（最多 5000 条） */
    List<Map<String, Object>> exportRecords(Map<String, Object> params);

    /** 最近失败明细：params 需含 limit */
    List<Map<String, Object>> recentFails(Map<String, Object> params);
}
