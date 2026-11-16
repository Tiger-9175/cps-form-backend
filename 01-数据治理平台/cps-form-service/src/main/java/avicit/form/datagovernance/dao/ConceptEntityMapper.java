package avicit.form.datagovernance.dao;


import avicit.form.datagovernance.common.base.BaseMapper;
import avicit.form.datagovernance.entity.ConceptEntity;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import java.util.List;

@Mapper
public interface ConceptEntityMapper extends BaseMapper<ConceptEntity> {
    List<ConceptEntity> findByModelId(@Param("modelId") Long modelId);
    void deleteByModelId(@Param("modelId") Long modelId);
}
