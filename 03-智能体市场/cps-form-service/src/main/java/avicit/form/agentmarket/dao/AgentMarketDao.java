package avicit.form.agentmarket.dao;

import avicit.form.agentmarket.entity.DataAgent;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/**
 * 智能体市场 Mapper
 *
 * <p>对应表 DG_AGENT，提供智能体的注册、查询、状态管理与使用统计。</p>
 *
 * @author agentmarket Team
 * @since 2026-10-22
 */
@Mapper
public interface AgentMarketDao {

    /** 注册（新增）智能体 */
    int insert(DataAgent agent);

    /** 更新智能体 */
    int update(DataAgent agent);

    /** 按主键查询智能体详情 */
    DataAgent findById(@Param("id") Long id);

    /** 分页查询智能体列表（支持 keyword/category/status 筛选） */
    List<DataAgent> findPage(Map<String, Object> params);

    /** 分页查询总记录数（与 findPage 同筛选条件） */
    int countPage(Map<String, Object> params);

    /** 更新智能体状态（发布/下架） */
    int updateStatus(@Param("id") Long id, @Param("status") String status);

    /** 使用次数 +1 */
    int increaseUseCount(@Param("id") Long id);

    /** 收藏计数 +1 */
    int increaseFavoriteCount(@Param("id") Long id);

    /** 收藏计数 -1（不低于 0） */
    int decreaseFavoriteCount(@Param("id") Long id);

    /** 删除智能体（物理删除） */
    int delete(@Param("id") Long id);

    /** 重算智能体平均评分与评分人数（提交评分评论后调用） */
    int refreshRating(@Param("id") Long id);
}
