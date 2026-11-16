package avicit.form.datagovernance.dao;


import avicit.form.datagovernance.entity.DataElement;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/**
 * 数据元数据访问接口
 *
 * @author datagovernance Team
 * @since 2026-08-19
 */
@Mapper
public interface DataElementDao {

    /** 根据 ID 查询数据元 */
    DataElement findById(@Param("id") Long id);

    /** 新增数据元 */
    void insert(Map<String, Object> params);

    /** 按 ID 更新数据元 */
    void update(Map<String, Object> params);

    /** 删除数据元 */
    void delete(@Param("id") Long id);

    /** 动态条件分页查询数据元（status / dataType / keyword 均为可选） */
    List<DataElement> findPage(Map<String, Object> params);

    /** 动态条件统计数据元总数 */
    int countPage(Map<String, Object> params);

    /** 查询全部数据元（供合规检查按编码匹配类型/格式） */
    List<DataElement> findAll();
}
