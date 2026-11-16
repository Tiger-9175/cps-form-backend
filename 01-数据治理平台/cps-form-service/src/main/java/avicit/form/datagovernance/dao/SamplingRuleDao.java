package avicit.form.datagovernance.dao;


import avicit.form.datagovernance.entity.SamplingRule;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 抽样规则数据访问接口
 * 提供 SAMPLING_RULE 表的 CRUD 操作和已启用规则查询
 */
@Mapper
public interface SamplingRuleDao {

    void insert(SamplingRule entity);

    void update(SamplingRule entity);

    void delete(@Param("id") Long id);

    SamplingRule findById(@Param("id") Long id);

    List<SamplingRule> findAll();

    List<SamplingRule> findAllEnabled();

    void updateLastRunTime(@Param("id") Long id);
}
