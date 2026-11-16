package avicit.form.datagovernance.dao;


import avicit.form.datagovernance.common.base.BaseMapper;
import avicit.form.datagovernance.entity.ConceptModel;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import java.util.List;

@Mapper
public interface ConceptModelMapper extends BaseMapper<ConceptModel> {
    // 自定义方法
    List<ConceptModel> findByCondition(@Param("keyword") String keyword, @Param("subjectArea") String subjectArea, @Param("status") String status);
    int countByName(@Param("modelName") String modelName);
}
