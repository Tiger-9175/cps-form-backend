package avicit.form.datagovernance.rest;

import avicit.form.datagovernance.common.ApiResponse;
import avicit.form.datagovernance.service.TrustScoreService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 数据可信度评分控制器。
 *
 * <p>场景9：基于时效性、完整性、准确性、关系性四个维度计算数据可信度评分。
 * 【架构优化】业务逻辑已迁移至 {@link TrustScoreService}，Controller 仅负责路由。</p>
 *
 * @author datagovernance Team
 */
@RestController
@RequestMapping("/api/form/trust")
public class TrustScoreController {

    @Autowired
    private TrustScoreService trustScoreService;

    /**
     * 获取指定表的可信度评分。
     */
    @GetMapping("/score/{tableName}")
    public ApiResponse<Map<String, Object>> getTrustScore(@PathVariable String tableName,
                                                           @RequestParam(required = false) String tablespace) {
        return ApiResponse.success(trustScoreService.calculateTrustScore(tableName, tablespace));
    }
}
