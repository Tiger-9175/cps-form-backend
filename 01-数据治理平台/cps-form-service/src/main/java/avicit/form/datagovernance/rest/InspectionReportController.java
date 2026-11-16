package avicit.form.datagovernance.rest;

import avicit.form.datagovernance.common.ApiResponse;
import avicit.form.datagovernance.dto.InspectionReportGenerateRequest;
import avicit.form.datagovernance.service.InspectionReportService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;
import java.util.HashMap;
import java.util.Map;

/**
 * 质量巡检报告控制器（AI辅助）
 * 集成 DeepSeek V4 模型，提供巡检报告生成、历史查询、详情、导出接口
 *
 * @author datagovernance Team
 * @since V3.9.0
 */
@RestController
@RequestMapping("/api/form/inspection")
public class InspectionReportController {

    @Autowired
    private InspectionReportService inspectionReportService;

    /**
     * 生成巡检报告（调用 DeepSeek AI）
     */
    @PostMapping("/generate")
    public ApiResponse<Map<String, Object>> generate(@RequestBody @Valid InspectionReportGenerateRequest request) {
        // scope 未传时默认 ALL
        String scope = request.getScope() != null ? request.getScope() : "ALL";
        String dateRange = request.getDateRange();
        Map<String, Object> data = inspectionReportService.generate(scope, dateRange);
        return ApiResponse.success(data);
    }

    /**
     * 历史报告列表
     */
    @GetMapping("/reports")
    public ApiResponse<Map<String, Object>> listReports(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize) {
        Map<String, Object> data = inspectionReportService.listReports(pageNum, pageSize);
        return ApiResponse.success(data);
    }

    /**
     * 报告详情
     */
    @GetMapping("/reports/{id}")
    public ApiResponse<Map<String, Object>> getReport(@PathVariable Long id) {
        Map<String, Object> data = inspectionReportService.getReport(id);
        if (data != null) {
            return ApiResponse.success(data);
        }
        return ApiResponse.fail("报告不存在");
    }

    /**
     * 导出报告（返回 Markdown 文本）
     */
    @GetMapping("/reports/{id}/export")
    public ApiResponse<Map<String, Object>> exportReport(@PathVariable Long id) {
        String content = inspectionReportService.exportReport(id);
        if (content != null) {
            Map<String, Object> data = new HashMap<>();
            data.put("content", content);
            return ApiResponse.success(data);
        }
        return ApiResponse.fail("报告不存在");
    }

    /**
     * 删除报告
     */
    @DeleteMapping("/reports/{id}")
    public ApiResponse<Map<String, Object>> deleteReport(@PathVariable Long id) {
        boolean success = inspectionReportService.deleteReport(id);
        if (success) {
            Map<String, Object> data = new HashMap<>();
            data.put("id", id);
            data.put("deleted", true);
            return ApiResponse.success(data);
        }
        return ApiResponse.fail("报告不存在或删除失败");
    }
}
