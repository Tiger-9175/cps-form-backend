package avicit.form.datagovernance.service;

import avicit.form.datagovernance.dto.ImprovementUpdateRequest;
import avicit.form.datagovernance.dto.ImprovementVO;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * 改进建议管理服务接口
 */
public interface IImprovementService {

    List<ImprovementVO> getImprovements(String orgCode, String status, String dimCode);

    void updateImprovement(Long id, Map<String, Object> data);

    void updateImprovement(Long id, ImprovementUpdateRequest request);

    void generateImprovements(String orgCode, Long snapshotId, Map<String, BigDecimal> dimScores, List<String> tables);
}
