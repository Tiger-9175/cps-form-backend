package avicit.form.datagovernance.dao;


import avicit.form.datagovernance.common.base.BaseMapper;
import avicit.form.datagovernance.entity.ModelTableTag;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import java.util.List;

@Mapper
public interface ModelTableTagMapper extends BaseMapper<ModelTableTag> {
    List<ModelTableTag> findByTableId(@Param("tableId") Long tableId);
    void deleteByTableId(@Param("tableId") Long tableId);
    void batchInsert(@Param("tags") List<ModelTableTag> tags);
}
