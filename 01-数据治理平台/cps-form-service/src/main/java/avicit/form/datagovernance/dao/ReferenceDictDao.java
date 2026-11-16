package avicit.form.datagovernance.dao;


import avicit.form.datagovernance.entity.ReferenceDict;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/**
 * 参考数据码表数据访问接口
 *
 * @author datagovernance Team
 * @since 2026-08-19
 */
@Mapper
public interface ReferenceDictDao {

    /** 根据 ID 查询码表 */
    ReferenceDict findById(@Param("id") Long id);

    /** 新增码表 */
    void insert(Map<String, Object> params);

    /** 按 ID 更新码表 */
    void update(Map<String, Object> params);

    /** 删除码表 */
    void delete(@Param("id") Long id);

    /** 动态条件分页查询码表（status / keyword 均为可选） */
    List<ReferenceDict> findPage(Map<String, Object> params);

    /** 动态条件统计码表总数 */
    int countPage(Map<String, Object> params);
}
