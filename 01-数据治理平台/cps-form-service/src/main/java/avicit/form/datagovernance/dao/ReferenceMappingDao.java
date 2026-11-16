package avicit.form.datagovernance.dao;


import avicit.form.datagovernance.entity.ReferenceMapping;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/**
 * 参考数据码值映射数据访问接口
 *
 * @author datagovernance Team
 * @since 2026-08-19
 */
@Mapper
public interface ReferenceMappingDao {

    /** 根据 ID 查询映射 */
    ReferenceMapping findById(@Param("id") Long id);

    /** 新增映射 */
    void insert(Map<String, Object> params);

    /** 按 ID 更新映射 */
    void update(Map<String, Object> params);

    /** 删除映射 */
    void delete(@Param("id") Long id);

    /** 动态条件分页查询映射（sourceSystem / targetSystem / keyword 均为可选） */
    List<ReferenceMapping> findPage(Map<String, Object> params);

    /** 动态条件统计映射总数 */
    int countPage(Map<String, Object> params);
}
