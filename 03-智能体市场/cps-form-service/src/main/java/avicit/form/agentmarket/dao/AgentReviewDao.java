package avicit.form.agentmarket.dao;

import avicit.form.agentmarket.entity.AgentReview;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 智能体评分评论 DAO（对应表 DG_AGENT_REVIEW）
 *
 * @author agentmarket Team
 * @since 2026-10-22
 */
@Mapper
public interface AgentReviewDao {

    /** 新增评分评论（使用序列 SEQ_DG_AGENT_REVIEW） */
    int insert(AgentReview review);

    /**
     * 分页查询某智能体的顶级评论列表（parentId IS NULL），
     * 按交互数（直接回复数）降序、评价时间倒序，并携带 replyCount。
     */
    List<AgentReview> findPage(@Param("agentId") Long agentId,
                               @Param("offset") int offset,
                               @Param("limit") int limit);

    /** 统计某智能体的顶级评论数（用于 TOP10 分页 total） */
    int countTopByAgent(@Param("agentId") Long agentId);

    /** 查询某顶级评论的回复列表（按时间升序） */
    List<AgentReview> findReplies(@Param("parentId") Long parentId);

    /** 按主键查评论（回复时校验父评论存在且归属同一智能体） */
    AgentReview findById(@Param("id") Long id);

    /** 统计某智能体的评论总数（含回复，删除智能体时级联清理用） */
    int countByAgent(@Param("agentId") Long agentId);

    /** 删除某智能体的全部评论（删除智能体时级联清理） */
    int deleteByAgent(@Param("agentId") Long agentId);
}
