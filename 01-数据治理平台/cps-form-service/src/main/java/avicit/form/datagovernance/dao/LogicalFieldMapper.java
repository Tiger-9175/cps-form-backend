package avicit.form.datagovernance.dao;


import avicit.form.datagovernance.common.base.BaseMapper;
import avicit.form.datagovernance.entity.LogicalField;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import java.util.List;

@Mapper
public interface LogicalFieldMapper extends BaseMapper<LogicalField> {
    List<LogicalField> findByTableId(@Param("tableId") Long tableId);
    void batchInsert(@Param("fields") List<LogicalField> fields);
    void deleteByTableId(@Param("tableId") Long tableId);
}
