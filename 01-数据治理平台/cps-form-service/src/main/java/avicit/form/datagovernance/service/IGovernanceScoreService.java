package avicit.form.datagovernance.service;

import avicit.form.datagovernance.dto.ScoreSummaryVO;
import avicit.form.datagovernance.entity.GovernanceScoreDetail;

import java.util.List;
import java.util.Map;

/**
 * 治理评分服务接口
 */
public interface IGovernanceScoreService {

    ScoreSummaryVO getSummary(String orgCode, String orgLevel);

    Map<String, Object> getRanking(String orgLevel, String parentOrgCode);

    Map<String, Object> getTrend(String orgCode, String orgLevel, String snapshotType, int weeks);

    List<GovernanceScoreDetail> getDimensionDetail(Long snapshotId);

    ScoreSummaryVO calculate(String orgType, String snapshotType);

    Map<String, Integer> getWeightConfig();

    void updateWeightConfig(Map<String, Integer> weights);

    Map<String, Object> diagnose(String orgCode, String orgLevel);

    Map<String, Object> getRootCause(String orgCode, String orgLevel, String dimCode);
}
