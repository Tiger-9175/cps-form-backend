package avicit.form.datagovernance.dao;


import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

@Mapper
public interface RelationOperationLogDao {

    void insert(Map<String, Object> record);

    List<Map<String, Object>> selectByRelationId(@Param("relationId") String relationId);

    List<Map<String, Object>> selectByPage(@Param("operationType") String operationType,
                                           @Param("childTable") String childTable,
                                           @Param("startRow") int startRow,
                                           @Param("endRow") int endRow);

    int selectCount(@Param("operationType") String operationType,
                    @Param("childTable") String childTable);
}