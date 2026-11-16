package avicit.form.datagovernance.dao;


import avicit.form.datagovernance.common.base.BaseMapper;
import avicit.form.datagovernance.entity.ComplianceItemMapping;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import java.util.List;

@Mapper
public interface ComplianceItemMappingMapper extends BaseMapper<ComplianceItemMapping> {

    List<ComplianceItemMapping> selectByRequirementId(@Param("requirementId") Long requirementId, @Param("offset") int offset, @Param("pageSize") int pageSize);
    long countByRequirementId(@Param("requirementId") Long requirementId);

    void batchInsert(@Param("list") List<ComplianceItemMapping> list);
}
