package avicit.form.datagovernance.dao;


import avicit.form.datagovernance.entity.ColumnLineage;
import avicit.form.datagovernance.entity.FKConstraintInfo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/**
 * 列级血缘数据访问接口
 */
@Mapper
public interface ColumnLineageDao {

    /**
     * 解析 Oracle FK 约束获取列级血缘
     * 注意：返回 FKConstraintInfo（Mapper XML resultType 为 FKConstraintInfo 实体，与接口签名保持一致）
     */
    List<FKConstraintInfo> parseFKConstraints(@Param("owner") String owner);

    /**
     * 查询下游血缘（从指定列的 parent 方向查找 child）
     */
    List<ColumnLineage> findDownstream(@Param("tableName") String tableName, @Param("columnName") String columnName);

    /**
     * 查询上游血缘（从指定列的 child 方向查找 parent）
     */
    List<ColumnLineage> findUpstream(@Param("tableName") String tableName, @Param("columnName") String columnName);

    /**
     * 按表名查询所有相关字段血缘
     */
    List<ColumnLineage> findByTable(@Param("tableName") String tableName);

    /**
     * 批量插入血缘数据
     */
    void batchInsert(@Param("list") List<Map<String, Object>> list);

    /**
     * 按主键删除单条列级血缘
     */
    void deleteById(@Param("id") Long id);

    /**
     * 清空字段血缘表
     * 供"构建字段血缘"重建前置调用：先清理旧数据再重建，防止重复累积。
     */
    void deleteAll();
}
