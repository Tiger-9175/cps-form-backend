package avicit.form.datagovernance.dao;


import avicit.form.datagovernance.entity.GovernanceImprovement;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 改进建议 DAO
 */
@Mapper
public interface GovernanceImprovementDao {

    /** 插入改进建议 */
    void insert(GovernanceImprovement entity);

    /** 根据ID查询 */
    GovernanceImprovement findById(@Param("id") Long id);

    /** 查询改进建议列表 */
    List<GovernanceImprovement> findList(@Param("orgCode") String orgCode,
                                          @Param("status") String status,
                                          @Param("dimCode") String dimCode);

    /** 更新改进建议 */
    void update(GovernanceImprovement entity);

    /** 统计改进建议数量 */
    int countImprovements(@Param("orgCode") String orgCode);
    int countOpenImprovements(@Param("orgCode") String orgCode);
}
