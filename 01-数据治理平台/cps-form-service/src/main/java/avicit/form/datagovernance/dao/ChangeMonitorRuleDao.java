package avicit.form.datagovernance.dao;


import avicit.form.datagovernance.entity.ChangeMonitorRule;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface ChangeMonitorRuleDao {
    void insert(ChangeMonitorRule entity);
    void update(ChangeMonitorRule entity);
    void delete(@Param("id") Long id);
    ChangeMonitorRule findById(@Param("id") Long id);
    List<ChangeMonitorRule> findAll();
    List<ChangeMonitorRule> findAllEnabled();
    void updateLastRunTime(@Param("id") Long id);
}
