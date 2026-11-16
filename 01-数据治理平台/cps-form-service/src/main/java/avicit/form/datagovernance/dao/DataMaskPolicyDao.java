package avicit.form.datagovernance.dao;


import avicit.form.datagovernance.entity.DataMaskPolicy;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 数据脱敏策略 DAO
 *
 * @author datagovernance Team
 * @since 2026-07-23
 */
@Mapper
public interface DataMaskPolicyDao {

    /** 查询所有策略 */
    List<DataMaskPolicy> findAll();

    /** 根据ID查询 */
    DataMaskPolicy findById(@Param("id") Long id);

    /** 根据分级编码查询启用的策略 */
    DataMaskPolicy findByGradeCode(@Param("gradeCode") String gradeCode);

    /** 新增 */
    void insert(DataMaskPolicy policy);

    /** 更新 */
    void update(DataMaskPolicy policy);

    /** 删除 */
    void delete(@Param("id") Long id);
}
