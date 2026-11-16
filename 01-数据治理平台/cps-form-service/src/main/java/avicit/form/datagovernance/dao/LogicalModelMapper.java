package avicit.form.datagovernance.dao;


import avicit.form.datagovernance.common.base.BaseMapper;
import avicit.form.datagovernance.entity.LogicalModel;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import java.util.List;

@Mapper
public interface LogicalModelMapper extends BaseMapper<LogicalModel> {
    List<LogicalModel> findByCondition(@Param("keyword") String keyword, @Param("layerCode") String layerCode, @Param("conceptModelId") Long conceptModelId, @Param("status") String status);
    long countByName(@Param("modelName") String modelName);
}
