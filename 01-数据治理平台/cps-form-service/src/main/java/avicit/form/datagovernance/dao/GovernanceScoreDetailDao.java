package avicit.form.datagovernance.dao;


import avicit.form.datagovernance.entity.GovernanceScoreDetail;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/**
 * 评分维度明细 DAO
 */
@Mapper
public interface GovernanceScoreDetailDao {

    /** 批量插入维度明细 */
    void insertDetails(@Param("list") List<Map<String, Object>> list);

    /** 根据快照ID查询维度明细 */
    List<GovernanceScoreDetail> findBySnapshotId(@Param("snapshotId") Long snapshotId);
}
