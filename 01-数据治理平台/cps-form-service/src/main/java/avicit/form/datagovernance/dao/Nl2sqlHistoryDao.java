package avicit.form.datagovernance.dao;


import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/**
 * NL2SQL历史记录数据访问接口
 * 用于管理自然语言转SQL（Natural Language to SQL）的查询历史记录
 */
@Mapper
public interface Nl2sqlHistoryDao {

    /**
     * 插入NL2SQL历史记录
     * @param params 历史记录参数
     */
    void insert(Map<String, Object> params);

    /**
     * 分页查询用户的NL2SQL历史记录
     * @param userId 用户ID
     * @param offset 偏移量
     * @param limit 每页数量
     * @return 历史记录列表
     */
    List<Map<String, Object>> selectHistoryList(@Param("userId") String userId, @Param("offset") int offset, @Param("limit") int limit);

    /**
     * 统计用户的NL2SQL历史记录总数
     * @param userId 用户ID
     * @return 记录总数
     */
    int countHistory(@Param("userId") String userId);

    /**
     * 根据ID查询NL2SQL历史记录
     * @param id 记录ID
     * @return 历史记录详情
     */
    Map<String, Object> selectById(@Param("id") Long id);

    /**
     * 更新收藏状态
     * @param id 记录ID
     * @param userId 用户ID
     * @param favorite 收藏状态（1-收藏，0-取消收藏）
     */
    void updateFavorite(@Param("id") Long id, @Param("userId") String userId, @Param("favorite") int favorite);

    /**
     * 查询用户收藏的NL2SQL记录
     * @param userId 用户ID
     * @return 收藏的记录列表
     */
    List<Map<String, Object>> selectFavorites(@Param("userId") String userId);

    /**
     * 更新收藏备注名称
     * @param id 记录ID
     * @param userId 用户ID
     * @param favoriteName 收藏备注名称
     */
    void updateFavoriteName(@Param("id") Long id, @Param("userId") String userId, @Param("favoriteName") String favoriteName);

    /**
     * 取消收藏（将 FAVORITED 置为 0，保留历史记录）
     * @param id 记录ID
     * @param userId 用户ID
     */
    void deleteFavorite(@Param("id") Long id, @Param("userId") String userId);

    /**
     * 统计用户收藏查询数量
     * @param userId 用户ID
     * @return 收藏查询总数
     */
    int countFavorites(@Param("userId") String userId);
}
