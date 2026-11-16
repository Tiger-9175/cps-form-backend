package avicit.form.datagovernance.dao;


import avicit.form.datagovernance.common.base.BaseMapper;
import avicit.form.datagovernance.entity.LogicalTag;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import java.util.List;

@Mapper
public interface LogicalTagMapper extends BaseMapper<LogicalTag> {
    List<LogicalTag> findByTableId(@Param("tableId") Long tableId);
    List<LogicalTag> findByTableIds(@Param("tableIds") List<Long> tableIds);
    void deleteByTableId(@Param("tableId") Long tableId);
    void batchInsert(@Param("tags") List<LogicalTag> tags);
}
