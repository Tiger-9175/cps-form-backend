package avicit.form.agentmarket.dao;

import avicit.form.agentmarket.entity.AgentEvent;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;
import java.util.Map;

/**
 * 用量看板三期 DAO：行为事件 + 日汇总。
 *
 * <p>params 约定与 {@link AgentInvokeLogDao} 一致：
 * startDate / endDate / agentId / deptId。</p>
 *
 * @author agentmarket Team
 * @since 2026-11-04
 */
@Mapper
public interface AgentAnalyticsDao {

    /** 写入一条行为事件（使用序列 SEQ_DG_AGENT_EVENT） */
    int insertEvent(AgentEvent event);

    /** 漏斗：按事件类型统计次数与去重人数 */
    List<Map<String, Object>> funnel(Map<String, Object> params);

    /** 留存：窗口内首日队列的 D1 / D7 / D30 回访人数 */
    List<Map<String, Object>> retention(Map<String, Object> params);

    /** 把某一天的调用日志汇总进 DG_AGENT_STAT_DAILY（MERGE，可重复执行） */
    int mergeDay(Map<String, Object> params);

    /** 日汇总趋势：statDate / total / success / fail / costSum / userCnt */
    List<Map<String, Object>> statTrend(Map<String, Object> params);

    /** 最近一次汇总日期（yyyy-MM-dd），无数据返回 null */
    String latestStatDate();

    /** 已上架但窗口内零调用的智能体（治理提醒用） */
    List<Map<String, Object>> idleAgents(Map<String, Object> params);
}
