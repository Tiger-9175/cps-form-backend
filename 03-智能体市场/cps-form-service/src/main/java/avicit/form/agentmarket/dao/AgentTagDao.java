package avicit.form.agentmarket.dao;

import avicit.form.agentmarket.entity.AgentTag;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 智能体标签 DAO（对应表 DG_AGENT_TAG）
 *
 * @author agentmarket Team
 * @since 2026-10-22
 */
@Mapper
public interface AgentTagDao {

    /** 查询全部标签（按排序值升序） */
    List<AgentTag> findAll();

    /** 新增标签（使用序列 SEQ_DG_AGENT_TAG 生成主键） */
    int insert(AgentTag tag);

    /** 删除标签 */
    int delete(@Param("id") Long id);

    /** 更新标签名称与排序 */
    int update(AgentTag tag);

    /** 按名称统计（排除自身，用于重命名重名校验） */
    int countByNameExclude(@Param("id") Long id, @Param("tagName") String tagName);

    /** 按名称统计（用于重名校验，0=不存在） */
    int countByName(@Param("tagName") String tagName);
}
