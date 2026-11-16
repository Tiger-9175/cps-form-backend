package avicit.form.datagovernance.dao;


import avicit.form.datagovernance.common.base.BaseMapper;
import avicit.form.datagovernance.entity.ColumnAccessPolicy;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import java.util.List;

@Mapper
public interface ColumnAccessPolicyMapper extends BaseMapper<ColumnAccessPolicy> {

    List<ColumnAccessPolicy> selectByTable(@Param("tableName") String tableName, @Param("offset") int offset, @Param("pageSize") int pageSize);
    long countByTable(@Param("tableName") String tableName);
}
