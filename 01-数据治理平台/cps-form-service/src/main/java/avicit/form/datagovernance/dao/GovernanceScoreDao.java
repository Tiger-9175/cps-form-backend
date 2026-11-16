package avicit.form.datagovernance.dao;


import avicit.form.datagovernance.entity.GovernanceScoreSnapshot;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/**
 * 治理评分快照 DAO
 */
@Mapper
public interface GovernanceScoreDao {

    /** 保存评分快照 */
    void insertSnapshot(Map<String, Object> params);

    /** 根据ID查询快照 */
    GovernanceScoreSnapshot findById(@Param("id") Long id);

    /** 查询最新快照（全局） */
    GovernanceScoreSnapshot findLatestGlobal();

    /** 查询指定组织的最新快照 */
    GovernanceScoreSnapshot findLatestByOrg(@Param("orgCode") String orgCode,
                                            @Param("orgLevel") String orgLevel);

    /** 查询评分趋势 */
    List<GovernanceScoreSnapshot> findTrend(@Param("orgCode") String orgCode,
                                            @Param("orgLevel") String orgLevel,
                                            @Param("snapshotType") String snapshotType,
                                            @Param("limit") int limit);

    /** 查询排名 */
    List<Map<String, Object>> findRanking(@Param("orgLevel") String orgLevel,
                                          @Param("parentOrgCode") String parentOrgCode);

    /** 上期排名（用于计算排名变动） */
    List<Map<String, Object>> findPrevRanking(@Param("orgLevel") String orgLevel,
                                              @Param("parentOrgCode") String parentOrgCode);

    /** 上次快照（用于计算变化量） */
    GovernanceScoreSnapshot findPrevious(@Param("orgCode") String orgCode,
                                         @Param("orgLevel") String orgLevel);

    // ======================== [GovernanceScore] Phase1: 数据源查询 ========================

    /**
     * 查询表→组织归属映射
     * 从 DG_TABLE_BUSINESS_META 获取 TABLE_NAME 和 OWNER_DEPT，
     * 同时兼容 ALL_TABLES 中尚未在 DG_TABLE_BUSINESS_META 中注册的表。
     * @return [{TABLE_NAME, OWNER_DEPT}, ...]
     */
    List<Map<String, Object>> findTableOrgMapping();
}
