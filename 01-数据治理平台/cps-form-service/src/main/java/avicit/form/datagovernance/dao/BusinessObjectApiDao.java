package avicit.form.datagovernance.dao;


import avicit.form.datagovernance.entity.BusinessObjectApi;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/**
 * 业务对象-API映射数据访问接口 (BUSINESS_OBJECT_API)
 *
 * <p>记录业务对象与数据API的映射关系，标注该API服务于业务对象的用途。
 * 支持按业务对象ID查询其关联API、单条与批量新增、按业务对象ID清除关联。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-28
 */
@Mapper
public interface BusinessObjectApiDao {

    /**
     * 根据业务对象ID查询其关联的API映射列表
     * @param businessObjectId 业务对象ID
     * @return API映射列表
     */
    List<BusinessObjectApi> findByBusinessObjectId(@Param("businessObjectId") Long businessObjectId);

    /**
     * 新增业务对象-API映射
     * @param params 参数 map，主键通过 selectKey 回写到 params 的 "id" 键
     */
    void insert(Map<String, Object> params);

    /**
     * 根据业务对象ID删除其所有关联的API映射
     * @param businessObjectId 业务对象ID
     */
    void deleteByBusinessObjectId(@Param("businessObjectId") Long businessObjectId);

    /**
     * 批量新增业务对象-API映射
     * @param list 参数 map 列表，每个元素描述一条映射记录
     */
    void batchInsert(@Param("list") List<Map<String, Object>> list);
}
