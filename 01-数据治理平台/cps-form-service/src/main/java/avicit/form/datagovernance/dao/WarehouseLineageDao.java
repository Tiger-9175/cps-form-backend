package avicit.form.datagovernance.dao;


import avicit.form.datagovernance.entity.WarehouseLineage;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 数仓分层血缘数据访问接口
 *
 * @author datagovernance Team
 * @since 2026-08-02
 */
@Mapper
public interface WarehouseLineageDao {

    /** 查询所有有效血缘 */
    List<WarehouseLineage> findAll();

    /** 按ID查询 */
    WarehouseLineage findById(@Param("id") Long id);

    /** 按源表查询下游血缘 */
    List<WarehouseLineage> findBySourceTable(@Param("sourceTable") String sourceTable);

    /** 按目标表查询上游血缘 */
    List<WarehouseLineage> findByTargetTable(@Param("targetTable") String targetTable);

    /** 按分层查询 */
    List<WarehouseLineage> findByLayer(@Param("layerCode") String layerCode);

    /** 按任务名称查询 */
    List<WarehouseLineage> findByTaskName(@Param("taskName") String taskName);

    /** 按来源类型查询 */
    List<WarehouseLineage> findBySource(@Param("source") String source);

    /** 检查是否已存在（按源表+目标表+任务名去重） */
    int countByKey(@Param("sourceTable") String sourceTable,
                   @Param("targetTable") String targetTable,
                   @Param("taskName") String taskName);

    /** 新增 */
    void insert(WarehouseLineage record);

    /** 批量新增 */
    void batchInsert(@Param("list") List<WarehouseLineage> list);

    /** 更新 */
    void update(WarehouseLineage record);

    /** 软删除（置无效） */
    void invalidate(@Param("id") Long id);

    /** 标记已验证 */
    void verify(@Param("id") Long id);

    /** 硬删除 */
    void delete(@Param("id") Long id);

    /** 按源表+目标表删除（用于重新采集时先清除旧数据） */
    void deleteByTables(@Param("sourceTable") String sourceTable,
                        @Param("targetTable") String targetTable);
}
