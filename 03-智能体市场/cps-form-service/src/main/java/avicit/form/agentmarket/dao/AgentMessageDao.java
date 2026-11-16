package avicit.form.agentmarket.dao;

import avicit.form.agentmarket.entity.AgentMessage;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 人机交互消息 DAO（对应表 DG_AGENT_MESSAGE）
 *
 * @author agentmarket Team
 * @since 2026-11-02
 */
@Mapper
public interface AgentMessageDao {

    /** 新增一条消息（使用序列 SEQ_DG_AGENT_MESSAGE） */
    int insert(AgentMessage message);

    /** 查询会话内全部未删除消息（按时间正序） */
    List<AgentMessage> findByConversation(@Param("conversationId") Long conversationId);

    /** 清空会话消息（逻辑删除） */
    int softDeleteByConversation(@Param("conversationId") Long conversationId);

    /** 消息条数（未删除） */
    int countByConversation(@Param("conversationId") Long conversationId);
}
