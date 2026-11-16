package avicit.form.datagovernance.dao;


import avicit.form.datagovernance.entity.OracleColumnPatternInfo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/**
 * Oracle数据剖析与采样数据访问接口
 * 用于自动化关系发现算法的数据源。
 *
 * <p>职责划分：</p>
 * <ul>
 *   <li>本接口仅保留数据剖析（Data Profiling）相关方法：数据类型查询、抽样值查询、值存在性检查</li>
 *   <li>基础的元数据查询（表空间、表列表、字段列表）已统一至 {@link QualityCheckDao}</li>
 * </ul>
 */
@Mapper
public interface OracleMetaDao {

    /**
     * 查询指定表+字段的数据类型
     * @param schema 业务表所属的Oracle schema（用户）
     * @param tableName 表名
     * @param columnName 字段名
     * @return 数据类型字符串（如NUMBER(19), VARCHAR2(200)），未找到返回null
     */
    String selectDataType(@Param("schema") String schema, @Param("tableName") String tableName, @Param("columnName") String columnName);

    /**
     * 获取指定表字段的抽样值（前N条非空值）
     * @param schema 业务表所属的Oracle schema（用户）
     * @param tableName 表名
     * @param columnName 字段名
     * @param limit 抽样数量
     * @return 抽样值列表
     */
    List<Object> getSampleColumnValues(@Param("schema") String schema,
                                        @Param("tableName") String tableName,
                                        @Param("columnName") String columnName,
                                        @Param("limit") int limit);

    /**
     * 批量检查多个值在表字段中是否存在（返回存在的值列表）
     * @param schema 业务表所属的Oracle schema（用户）
     * @param tableName 表名
     * @param columnName 字段名
     * @param values 要检查的值列表
     * @return 存在于表中的值列表
     */
    List<Object> checkValuesExist(@Param("schema") String schema,
                                   @Param("tableName") String tableName,
                                   @Param("columnName") String columnName,
                                   @Param("values") List<Object> values);

    /**
     * 获取指定表的基本信息（含最后分析时间和行数）
     * @param tableName 表名
     * @param tablespace 表空间名（可选）
     * @return 表信息，包含 tableName、tablespace、lastAnalyzed、numRows
     */
    Map<String, Object> getTableInfo(@Param("tableName") String tableName,
                                     @Param("tablespace") String tablespace);

    /**
     * 查询指定表的主键列名
     * @param tableName 表名
     * @param owner Oracle schema/Owner
     * @return 主键列名列名，未找到返回null
     */
    String getPrimaryKeyColumn(@Param("tableName") String tableName, @Param("owner") String owner);

    /**
     * 批量取指定 owner 下所有表的主键列（含 POSITION），用于构建「表名 → 首个主键列」映射。
     *
     * <p>性能优化 2026-10：替代逐表调用 {@link #getPrimaryKeyColumn} 的 N 次数据字典查询
     * （原实现虽用 CompletableFuture 并行，但仍受线程池与连接池限制，表多时累计耗时明显）。</p>
     *
     * <p>为规避「ALL_CONS_COLUMNS ⋈ ALL_CONSTRAINTS 上聚合代价约 2.7s」的已知问题，
     * 该语句返回明细行、不做 GROUP BY；由调用方按 POSITION 取每表首个主键列。</p>
     *
     * @param owner Oracle schema/Owner
     * @return 每行含 tableName / columnName / position，按 (tableName, position) 升序
     */
    List<Map<String, Object>> getPrimaryKeyColumnsByOwner(@Param("owner") String owner);

    /**
     * 查询指定表的所有列
     * @param tableName 表名
     * @return 列信息列表，含COLUMN_NAME、DATA_TYPE等
     */
    List<Map<String, Object>> getTableColumns(@Param("tableName") String tableName);

    /**
     * 按 LIKE 模式查询所有表的特定字段
     * @param owner Oracle schema/Owner
     * @param pattern LIKE 匹配模式（如 "%_ID"）
     * @return 字段列表（OracleColumnPatternInfo 实体，含 columnName/tableName）
     * 注意：返回 OracleColumnPatternInfo（Mapper XML resultType 为 OracleColumnPatternInfo 实体，与接口签名保持一致）
     */
    List<OracleColumnPatternInfo> getAllColumnsLikePattern(@Param("owner") String owner, @Param("pattern") String pattern);
}
