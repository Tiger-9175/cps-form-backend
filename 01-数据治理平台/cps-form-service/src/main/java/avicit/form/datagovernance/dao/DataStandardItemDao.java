package avicit.form.datagovernance.dao;


import avicit.form.datagovernance.dto.DataStandardItemVO;
import avicit.form.datagovernance.entity.DataStandardItem;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/**
 * 数据标准条目 DAO
 *
 * <p><b>P2-2 整改说明</b>：原 selectByPage/selectById/selectByCode/selectByCatalogId/
 * selectByNameAndType 返回 {@code Map<String, Object>}，已替换为强类型
 * {@link DataStandardItemVO}（继承 {@link DataStandardItem}，扩展 catalogName 关联字段）。
 * insert/update 入参由 Map 替换为 {@link DataStandardItem}。
 * countByType/countByCatalog/countBySeverity 为聚合统计，保留 Map 返回。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-22
 */
@Mapper
public interface DataStandardItemDao extends DataStandardItemMapper {

    /**
     * 分页查询（JOIN 目录表获取 catalogName）
     */
    List<DataStandardItemVO> selectByPage(@Param("keyword") String keyword,
                                          @Param("catalogId") Long catalogId,
                                          @Param("standardType") String standardType,
                                          @Param("severity") String severity,
                                          @Param("status") String status,
                                          @Param("offset") int offset,
                                          @Param("limit") int limit);

    /**
     * 统计数量
     */
    int countByPage(@Param("keyword") String keyword,
                    @Param("catalogId") Long catalogId,
                    @Param("standardType") String standardType,
                    @Param("severity") String severity,
                    @Param("status") String status);

    /**
     * 按ID查询（JOIN 目录表获取 catalogName）
     */
    DataStandardItemVO selectById(@Param("id") Long id);

    /**
     * 按编码查询
     */
    DataStandardItemVO selectByCode(@Param("itemCode") String itemCode);

    /**
     * 按目录ID查询条目列表
     */
    List<DataStandardItemVO> selectByCatalogId(@Param("catalogId") Long catalogId);

    /**
     * 新增（Entity 入参）
     */
    int insert(DataStandardItem item);

    /**
     * 更新（Entity 入参，动态 set）
     */
    int update(DataStandardItem item);

    /**
     * 更新状态
     */
    int updateStatus(@Param("id") Long id, @Param("status") String status);

    /**
     * 删除
     */
    int delete(@Param("id") Long id);

    /**
     * 按类型统计（聚合查询，保留 Map 返回）
     */
    List<Map<String, Object>> countByType();

    /**
     * 按目录统计（聚合查询，保留 Map 返回）
     */
    List<Map<String, Object>> countByCatalog();

    /**
     * 按严重程度统计（聚合查询，保留 Map 返回）
     */
    List<Map<String, Object>> countBySeverity();

    /**
     * 按名称和类型查询（用于批量导入去重）
     */
    DataStandardItemVO selectByNameAndType(@Param("itemName") String itemName,
                                           @Param("standardType") String standardType);
}
