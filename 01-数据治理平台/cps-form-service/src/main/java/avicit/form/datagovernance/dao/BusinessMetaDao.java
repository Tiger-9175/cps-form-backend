package avicit.form.datagovernance.dao;


import avicit.form.datagovernance.entity.BusinessTerm;
import avicit.form.datagovernance.entity.ColumnBusinessMeta;
import avicit.form.datagovernance.entity.OracleColumnInfo;
import avicit.form.datagovernance.entity.TableBusinessInfo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/**
 * 业务元数据访问接口
 * 提供表和字段的业务元数据查询功能，包括业务术语关联
 * 重要约定：tablespace 参数代表表空间名（tablespace），而非 Oracle 用户名（owner）
 */
@Mapper
public interface BusinessMetaDao {

    List<ColumnBusinessMeta> getColumnBusinessMeta(@Param("tableName") String tableName);

    TableBusinessInfo getTableBusinessMeta(@Param("tableName") String tableName);

    List<BusinessTerm> getApprovedBusinessTerms();

    boolean checkTableExists(@Param("tableName") String tableName, @Param("tablespace") String tablespace);

    List<OracleColumnInfo> getTableColumns(@Param("tableName") String tableName, @Param("tablespace") String tablespace);

    /**
     * 一次取全部治理范围内物理表（表空间 + 表名），供 /schema/tree 构树（替代按表空间循环）。
     *
     * <p>过滤条件与原 {@code QualityCheckDao#getTablesByTablespace} 完全一致
     * （OWNER 白名单 + DG_/RS_ 前缀排除），但不按表空间过滤、由 Java 侧分组。</p>
     *
     * @return 每行含 TABLESPACE_NAME / TABLE_NAME（按 表空间, 表名 升序）
     */
    List<Map<String, Object>> findAllTablesWithTablespace();

    /**
     * 一次取全部治理范围内物理表的注释（ALL_TAB_COMMENTS），供 /schema/table-summaries 返回表中文名。
     *
     * <p>过滤条件与 {@link #findAllTablesWithTablespace} 完全一致，保证与摘要表的表集合一致；
     * 按 (TABLESPACE_NAME, TABLE_NAME) 分组，最多一行。</p>
     *
     * @return 每行含 TABLESPACE_NAME / TABLE_NAME / COMMENTS
     */
    List<Map<String, Object>> findAllTableComments();

    /**
     * 批量取多张表的列明细（含注释），供数据标准「按表管理」装配列时替代逐表 getTableColumns（N+1 消除）。
     *
     * <p>SELECT 列与 WHERE 过滤条件与 {@link #getTableColumns} 完全一致，仅把单表等值改为 IN 列表；
     * 额外返回 tableName / tablespace 两列供调用方分组。调用方应只传当前页的表名。</p>
     *
     * @param tableNames 表名列表（非空；建议去重后传入）
     * @return 每行含 tableName / tablespace / columnName / dataType / dataLength /
     *         dataPrecision / dataScale / nullable / comments
     */
    List<Map<String, Object>> getTableColumnsBatch(@Param("tableNames") List<String> tableNames);

    /**
     * 获取所有业务表的基本信息（用于 NL2SQL 问题建议）
     *
     * <p>注意：SQL 带 ROWNUM&lt;=50 截断，治理边界内实为 685 张表。
     * 需要完整表清单（数据标准绑定「按表管理」）请用 {@link #getTablesPaged}。</p>
     */
    List<Map<String, Object>> getAllTables();

    /**
     * 按表名精确查询所属表空间（治理边界内）。
     *
     * <p>替代原先用 {@link #getAllTables()}（带 ROWNUM&lt;=50 截断）遍历匹配的做法：
     * 截断清单之外的 600+ 张表会全部解析失败并被兜底成 "DEFAULT" 表空间。</p>
     *
     * @param tableName 表名（大小写不敏感）
     * @return 表空间名；不存在时返回 null
     */
    String findTablespaceByTableName(@Param("tableName") String tableName);

    /**
     * 按表空间 / 关键字筛选 + 分页查询治理边界内的物理表（2026-09-12 新增）
     *
     * <p>去重维度为 (TABLESPACE_NAME, TABLE_NAME)，与 {@link #countTables} 条件同源。</p>
     *
     * @param tablespace 表空间，可选
     * @param keyword    表名模糊关键字，可选
     * @param offset     起始行（0 基）
     * @param limit      每页条数
     * @return 每项含 TABLESPACE_NAME / TABLE_NAME / OWNER
     */
    List<Map<String, Object>> getTablesPaged(@Param("tablespace") String tablespace,
                                            @Param("keyword") String keyword,
                                            @Param("offset") int offset,
                                            @Param("limit") int limit);

    /** 与 {@link #getTablesPaged} 条件一致的总数 */
    int countTables(@Param("tablespace") String tablespace,
                    @Param("keyword") String keyword);

    /** 治理边界内的表空间清单（去重、升序） */
    List<String> getTablespaces();
}
