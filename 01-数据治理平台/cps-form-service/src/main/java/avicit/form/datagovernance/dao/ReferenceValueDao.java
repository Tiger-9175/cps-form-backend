package avicit.form.datagovernance.dao;


import avicit.form.datagovernance.entity.ReferenceValue;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/**
 * 参考数据码值数据访问接口
 *
 * @author datagovernance Team
 * @since 2026-08-19
 */
@Mapper
public interface ReferenceValueDao {

    /** 根据 ID 查询码值 */
    ReferenceValue findById(@Param("id") Long id);

    /** 根据码表 ID 查询码值列表 */
    List<ReferenceValue> findByDictId(@Param("dictId") Long dictId);

    /** 新增码值 */
    void insert(Map<String, Object> params);

    /** 按 ID 更新码值 */
    void update(Map<String, Object> params);

    /** 删除码值 */
    void delete(@Param("id") Long id);

    /** 按码表 ID 删除其下全部码值（级联删除） */
    void deleteByDictId(@Param("dictId") Long dictId);
}
