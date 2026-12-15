package avicit.form.dataproduct.governance.dao;

import avicit.form.dataproduct.governance.domain.DpFeedback;
import avicit.form.dataproduct.governance.domain.DpFeedbackCluster;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/** 反馈 / 聚类 / 血缘 / 审计 DAO（XML: governance/dao/DpGovernanceMapper.xml）。 */
public interface DpGovernanceDao {

    List<DpFeedback> selectFeedbackPage(@Param("keyword") String keyword,
                                        @Param("status") String status,
                                        @Param("sourceType") String sourceType,
                                        @Param("severity") String severity,
                                        @Param("offset") int offset,
                                        @Param("pageSize") int pageSize);

    long countFeedback(@Param("keyword") String keyword,
                       @Param("status") String status,
                       @Param("sourceType") String sourceType,
                       @Param("severity") String severity);

    DpFeedback selectFeedbackById(@Param("id") Long id);

    int insertFeedback(DpFeedback feedback);

    int updateFeedback(DpFeedback feedback);

    int updateFeedbackStatus(@Param("id") Long id,
                             @Param("status") String status,
                             @Param("operator") String operator);

    int refreshClusterSize(@Param("clusterId") Long clusterId);

    List<DpFeedbackCluster> selectClusters();

    DpFeedbackCluster selectClusterById(@Param("id") Long id);

    int countClusterCode(@Param("code") String code);

    int insertCluster(DpFeedbackCluster cluster);

    int insertLineage(@Param("srcType") String srcType,
                      @Param("srcId") String srcId,
                      @Param("dstType") String dstType,
                      @Param("dstId") String dstId,
                      @Param("relation") String relation);

    List<Map<String, Object>> selectLineagePage(@Param("srcType") String srcType,
                                                @Param("srcId") String srcId,
                                                @Param("dstType") String dstType,
                                                @Param("dstId") String dstId,
                                                @Param("offset") int offset,
                                                @Param("pageSize") int pageSize);

    long countLineage(@Param("srcType") String srcType,
                      @Param("srcId") String srcId,
                      @Param("dstType") String dstType,
                      @Param("dstId") String dstId);

    int insertAudit(@Param("module") String module,
                    @Param("action") String action,
                    @Param("bizType") String bizType,
                    @Param("bizId") String bizId,
                    @Param("detail") String detail,
                    @Param("userId") String userId,
                    @Param("userName") String userName,
                    @Param("ip") String ip);

    List<Map<String, Object>> selectAuditPage(@Param("module") String module,
                                              @Param("action") String action,
                                              @Param("offset") int offset,
                                              @Param("pageSize") int pageSize);

    long countAudit(@Param("module") String module, @Param("action") String action);
}
