package avicit.form.agentmarket.dao;

import avicit.form.agentmarket.entity.DataAgent;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 智能体收藏关系 DAO（对应表 DG_AGENT_FAVORITE）
 *
 * @author agentmarket Team
 * @since 2026-10-22
 */
@Mapper
public interface AgentFavoriteDao {

    /** 新增收藏关系（使用序列 SEQ_DG_AGENT_FAVORITE） */
    void insert(@Param("agentId") Long agentId, @Param("userId") String userId);

    /** 删除收藏关系 */
    void delete(@Param("agentId") Long agentId, @Param("userId") String userId);

    /** 判断是否已收藏（返回记录数，0=未收藏，1=已收藏） */
    int exists(@Param("agentId") Long agentId, @Param("userId") String userId);

    /** 查询用户收藏的智能体列表（关联 DG_AGENT，按收藏时间倒序） */
    List<DataAgent> findAgentsByUser(@Param("userId") String userId);

    /** 统计某智能体被收藏的总次数 */
    int countByAgent(@Param("agentId") Long agentId);

    /** 删除某智能体的全部收藏关系（删除智能体时级联清理） */
    int deleteByAgent(@Param("agentId") Long agentId);
}
