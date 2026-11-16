package avicit.form.datagovernance.common.base;

import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * MyBatis Mapper 泛型基类
 *
 * <p>封装通用的 CRUD 操作，子类继承后只需声明自定义查询方法。
 * 配套的 XML Mapper 需提供以下 SQL ID：</p>
 *
 * <table>
 *   <tr><th>方法</th><th>XML SQL ID</th><th>说明</th></tr>
 *   <tr><td>insert</td><td>insert</td><td>插入（含 selectKey 序列主键）</td></tr>
 *   <tr><td>updateById</td><td>updateById</td><td>按主键更新</td></tr>
 *   <tr><td>deleteById</td><td>deleteById</td><td>按主键删除</td></tr>
 *   <tr><td>selectById</td><td>selectById</td><td>按主键查询</td></tr>
 *   <tr><td>selectList</td><td>selectList</td><td>全量查询（慎用，建议用分页）</td></tr>
 *   <tr><td>selectPage</td><td>selectPage</td><td>分页查询（offset + pageSize）</td></tr>
 *   <tr><td>selectCount</td><td>selectCount</td><td>总数统计</td></tr>
 * </table>
 *
 * @param <T> 实体类型
 * @author datagovernance Team
 * @since 2026-07-28
 */
public interface BaseMapper<T> {

    /**
     * 插入一条记录（XML 中通过 selectKey 回填主键）
     *
     * @param entity 实体对象
     * @return 影响行数
     */
    int insert(T entity);

    /**
     * 按主键更新
     *
     * @param entity 实体对象（需含 id）
     * @return 影响行数
     */
    int updateById(T entity);

    /**
     * 按主键删除
     *
     * @param id 主键
     * @return 影响行数
     */
    int deleteById(@Param("id") Long id);

    /**
     * 按主键查询
     *
     * @param id 主键
     * @return 实体对象，不存在时返回 null
     */
    T selectById(@Param("id") Long id);

    /**
     * 全量查询（慎用，数据量大时请用 selectPage）
     *
     * @return 实体列表
     */
    List<T> selectList();

    /**
     * 分页查询
     *
     * @param offset   偏移量（由 PageQuery.getOffset() 计算）
     * @param pageSize 每页条数
     * @return 当前页数据列表
     */
    List<T> selectPage(@Param("offset") int offset, @Param("pageSize") int pageSize);

    /**
     * 总数统计
     *
     * @return 总记录数
     */
    long selectCount();
}
