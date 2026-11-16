package avicit.form.datagovernance.dao;


import avicit.form.datagovernance.common.base.BaseMapper;
import avicit.form.datagovernance.entity.LogicalTable;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import java.util.List;

@Mapper
public interface LogicalTableMapper extends BaseMapper<LogicalTable> {
    List<LogicalTable> findByModelId(@Param("modelId") Long modelId);
    void deleteByModelId(@Param("modelId") Long modelId);
}
