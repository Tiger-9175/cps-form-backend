package avicit.form.agentmarket.dao;

import avicit.form.agentmarket.entity.AgentConversation;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/**
 * 人机交互会话 DAO（对应表 DG_AGENT_CONVERSATION）
 *
 * <p>所有查询方法都以 {@code userId} 作为第一过滤条件：会话是个人数据，
 * 越权读取必须在 SQL 层就被挡住，不能只靠前端隐藏。</p>
 *
 * @author agentmarket Team
 * @since 2026-11-02
 */
@Mapper
public interface AgentConversationDao {

    /** 新建会话（使用序列 SEQ_DG_AGENT_CONVERSATION） */
    int insert(AgentConversation conversation);

    /**
     * 按 ID + 归属用户查询会话（不存在或不属于该用户时返回 null）。
     * {@code userId} 传 null 表示不限制（仅供内部调用）。
     */
    AgentConversation findByIdAndUser(@Param("id") Long id, @Param("userId") String userId);

    /** 我的会话分页列表（params: userId / agentId / keyword / offset / limit） */
    List<AgentConversation> findPage(Map<String, Object> params);

    /** 我的会话总数（与 findPage 同筛选条件） */
    int countPage(Map<String, Object> params);

    /** 重命名（仅限本人） */
    int rename(@Param("id") Long id, @Param("title") String title,
               @Param("userId") String userId, @Param("operator") String operator);

    /** 软删除（仅限本人） */
    int softDelete(@Param("id") Long id, @Param("userId") String userId, @Param("operator") String operator);

    /**
     * 会话活跃度回写：消息数增量 + 最近活跃时间 + （可选）Dify 会话 ID。
     *
     * @param delta             消息增量（通常 1）
     * @param difyConversationId Dify 返回的会话 ID（为空则不覆盖）
     */
    int touch(@Param("id") Long id, @Param("difyConversationId") String difyConversationId,
              @Param("delta") int delta);

    /** 清空会话（删除智能体时级联清理，逻辑删除） */
    int softDeleteByAgent(@Param("agentId") Long agentId);

    /**
     * 多轮深度分布（用量看板）：按消息数分桶统计会话数。
     *
     * <p>params：startDate / endDate（yyyy-MM-dd，含首含尾）/ agentId（可空）。
     * 返回 bucket(1-2 / 3-6 / 7+) / convCount / msgCount。</p>
     */
    List<Map<String, Object>> depthDist(Map<String, Object> params);
}
