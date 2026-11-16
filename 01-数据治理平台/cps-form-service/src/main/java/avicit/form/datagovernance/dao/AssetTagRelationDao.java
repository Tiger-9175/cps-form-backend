package avicit.form.datagovernance.dao;


import avicit.form.datagovernance.entity.AssetTagRelation;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/**
 * 资产标签关联数据访问接口 (ASSET_TAG_RELATION)
 *
 * <p>记录业务对象与标签的多对多标注关系，含标注人与标注时间。
 * 支持按业务对象ID查询其标签、按标签ID查询其关联的业务对象、单条与批量打标、
 * 按业务对象ID清除全部标签关联。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-28
 */
@Mapper
public interface AssetTagRelationDao {

    /**
     * 根据业务对象ID查询其关联的标签列表
     * @param businessObjectId 业务对象ID
     * @return 标签关联列表
     */
    List<AssetTagRelation> findByBusinessObjectId(@Param("businessObjectId") Long businessObjectId);

    /**
     * 按业务对象ID批量查询标签关联（列表页批量富化，避免 N+1）
     *
     * @param ids 业务对象ID列表（非空）
     * @return 关联列表
     */
    List<AssetTagRelation> findByBusinessObjectIds(@Param("ids") List<Long> ids);

    /**
     * 根据标签ID查询其关联的业务对象列表
     * @param tagId 标签ID
     * @return 标签关联列表
     */
    List<AssetTagRelation> findByTagId(@Param("tagId") Long tagId);

    /**
     * 新增标签关联（打标）
     * @param params 参数 map，主键通过 selectKey 回写到 params 的 "id" 键
     */
    void insert(Map<String, Object> params);

    /**
     * 根据业务对象ID删除其所有标签关联
     * @param businessObjectId 业务对象ID
     */
    void deleteByBusinessObjectId(@Param("businessObjectId") Long businessObjectId);

    /**
     * 批量新增标签关联（批量打标）
     * @param list 参数 map 列表，每个元素描述一条关联记录
     */
    void batchInsert(@Param("list") List<Map<String, Object>> list);
}
