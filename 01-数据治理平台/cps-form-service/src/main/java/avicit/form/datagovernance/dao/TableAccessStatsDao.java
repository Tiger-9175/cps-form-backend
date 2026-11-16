package avicit.form.datagovernance.dao;


import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/**
 * 资产访问统计数据访问接口
 * 记录和查询资产访问行为，用于热度计算
 */
@Mapper
public interface TableAccessStatsDao {

    /**
     * 记录一次访问行为
     */
    void insert(Map<String, Object> params);

    /**
     * 获取热门表（按访问次数降序）
     */
    List<Map<String, Object>> getPopularTables(@Param("limit") int limit);

    /**
     * 获取资产统计概览（总表数/已编目数/敏感表数/总收藏数）
     */
    Map<String, Object> getStats();

    /**
     * 获取所有已用的标签及频次
     */
    List<Map<String, Object>> getTags();

    /**
     * 批量删除过期访问记录（保留最近 N 天）
     */
    int deleteOldRecords(@Param("days") int days);
}
