package avicit.form.datagovernance.dao;


import avicit.form.datagovernance.entity.BusinessObjectTable;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/**
 * 业务对象-表映射数据访问接口 (BUSINESS_OBJECT_TABLE)
 *
 * <p>记录业务对象与物理表的多对多映射关系，并标注该表在业务对象中承担的角色
 * （master-主表 / fact-事实表 / dim-维度表 / ref-参考表）。</p>
 *
 * <p>支持按业务对象ID查询其关联物理表、单条与批量新增、按业务对象ID清除关联。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-28
 */
@Mapper
public interface BusinessObjectTableDao {

    /**
     * 根据业务对象ID查询其关联的物理表映射列表
     * @param businessObjectId 业务对象ID
     * @return 表映射列表
     */
    List<BusinessObjectTable> findByBusinessObjectId(@Param("businessObjectId") Long businessObjectId);

    /**
     * 按表名批量查询映射（用于表元数据列表反查所属业务对象 → 聚合标签）
     *
     * @param tableNames 表名列表（非空）
     * @return 映射列表
     */
    List<BusinessObjectTable> findByTableNames(@Param("tableNames") List<String> tableNames);

    /**
     * 新增业务对象-表映射
     * @param params 参数 map，主键通过 selectKey 回写到 params 的 "id" 键
     */
    void insert(Map<String, Object> params);

    /**
     * 根据业务对象ID删除其所有关联的物理表映射
     * @param businessObjectId 业务对象ID
     */
    void deleteByBusinessObjectId(@Param("businessObjectId") Long businessObjectId);

    /**
     * 批量新增业务对象-表映射
     * @param list 参数 map 列表，每个元素描述一条映射记录
     */
    void batchInsert(@Param("list") List<Map<String, Object>> list);
}
