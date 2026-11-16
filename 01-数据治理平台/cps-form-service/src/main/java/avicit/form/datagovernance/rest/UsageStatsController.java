package avicit.form.datagovernance.rest;

import avicit.form.datagovernance.common.ApiResponse;
import avicit.form.datagovernance.service.UsageStatsService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 调用量统计控制器
 * 提供 API 调用量概览、调用记录分页、用户配额查询接口
 *
 * @author datagovernance Team
 * @since V3.8.0
 */
@RestController
@RequestMapping("/api/form/usage-stats")
public class UsageStatsController {

    @Autowired
    private UsageStatsService usageStatsService;

    /**
     * 获取调用量统计概览
     *
     * @param period   统计周期：MONTH / WEEK / DAY
     * @param userName 用户名（可选）
     * @return 包含总调用次数、成功率、平均响应时间、每日趋势的概览数据
     */
    @GetMapping("/overview")
    public ApiResponse<Map<String, Object>> getOverview(
            @RequestParam(defaultValue = "MONTH") String period,
            @RequestParam(required = false) String userName) {
        Map<String, Object> data = usageStatsService.getOverview(period, userName);
        return ApiResponse.success(data);
    }

    /**
     * 分页获取调用记录列表
     *
     * @param pageNum  页码
     * @param pageSize 每页大小
     * @param userName 用户名（可选）
     * @return 分页调用记录
     */
    @GetMapping("/records")
    public ApiResponse<Map<String, Object>> getRecords(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "20") int pageSize,
            @RequestParam(required = false) String userName) {
        Map<String, Object> data = usageStatsService.getRecords(pageNum, pageSize, userName);
        return ApiResponse.success(data);
    }

    /**
     * 获取用户配额信息
     *
     * @param userId 用户 ID
     * @return 配额详情
     */
    @GetMapping("/quota/{userId}")
    public ApiResponse<Map<String, Object>> getUserQuota(@PathVariable String userId) {
        Map<String, Object> data = usageStatsService.getUserQuota(userId);
        return ApiResponse.success(data);
    }
}
