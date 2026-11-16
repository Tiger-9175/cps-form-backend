package avicit.form.datagovernance.dao;


import avicit.form.datagovernance.common.base.BaseMapper;
import avicit.form.datagovernance.entity.LogicalRelation;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import java.util.List;

@Mapper
public interface LogicalRelationMapper extends BaseMapper<LogicalRelation> {
    List<LogicalRelation> findByModelId(@Param("modelId") Long modelId);
    void deleteByModelId(@Param("modelId") Long modelId);
}
