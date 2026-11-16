package avicit.form.datagovernance.dao;


import avicit.form.datagovernance.entity.ChangeImpactPrediction;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface ChangeImpactPredictionDao {
    void insert(ChangeImpactPrediction entity);
    void updateStatus(@Param("id") Long id, @Param("status") String status);
    /**
     * 就地更新聚合记录的 IMPACT_DETAIL JSON（用于明细粒度审核：只更改某一条受影响字段的状态）
     */
    void updateImpactDetail(@Param("id") Long id, @Param("impactDetail") String impactDetail);
    ChangeImpactPrediction findById(@Param("id") Long id);
    List<ChangeImpactPrediction> findPage(@Param("status") String status,
                                          @Param("offset") int offset, @Param("limit") int limit);
    int countByStatus(@Param("status") String status);
    List<ChangeImpactPrediction> findAll(@Param("status") String status);
}
