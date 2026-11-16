package avicit.form.datagovernance.dao;


import avicit.form.datagovernance.entity.TableGrowth;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 数据量增长趋势数据访问接口
 * 用于 DG_TABLE_GROWTH_SNAPSHOT 表的批量写入与趋势查询
 */
@Mapper
public interface TableGrowthDao {

    /**
     * 批量插入快照数据
     * @param list 快照数据列表
     */
    void batchInsert(@Param("list") List<TableGrowth> list);

    /**
     * 查询指定表的增长趋势
     * @param tableName 表名
     * @param limit 返回记录数
     * @return 趋势数据列表（按时间升序）
     */
    List<TableGrowth> findTrend(@Param("tableName") String tableName, @Param("limit") int limit);

    /**
     * 查询高增长表
     * @param threshold 增长率阈值（百分比）
     * @param limit 返回记录数
     * @return 高增长表列表（按增长率降序）
     */
    List<TableGrowth> findHighGrowth(@Param("threshold") double threshold, @Param("limit") int limit);

    /**
     * 查询最近一次快照信息
     * @return 包含 lastSnapshot 和 tableCount
     */
    TableGrowth findLatestSnapshot();
}
