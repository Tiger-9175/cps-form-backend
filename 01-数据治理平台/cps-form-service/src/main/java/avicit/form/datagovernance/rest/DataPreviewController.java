package avicit.form.datagovernance.rest;

import avicit.form.datagovernance.common.ApiResponse;
import avicit.form.datagovernance.dto.DataPreviewQueryRequest;
import avicit.form.datagovernance.service.DataPreviewService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;
import java.util.List;
import java.util.Map;

/**
 * 数据预览 Controller
 *
 * @author datagovernance Team
 * @since 2026-07-21
 */
@RestController
@RequestMapping("/api/form")
public class DataPreviewController {

    @Autowired
    private DataPreviewService dataPreviewService;

    /**
     * 获取表数据预览（前端调用 GET /data-preview/{tableId}）
     */
    @GetMapping("/data-preview/{tableId}")
    public ApiResponse<List<Map<String, Object>>> getTablePreview(
            @PathVariable String tableId,
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "50") int pageSize) {
        List<Map<String, Object>> rows = dataPreviewService.getTablePreview(tableId, pageNum, pageSize);
        int total = dataPreviewService.countTableRows(tableId);
        return ApiResponse.page(rows, total, pageNum, pageSize);
    }

    /**
     * 获取表结构信息
     */
    @GetMapping("/data-preview/schema/{tableId}")
    public ApiResponse<List<Map<String, Object>>> getTableSchema(@PathVariable String tableId) {
        return ApiResponse.success(dataPreviewService.getTableSchema(tableId));
    }

    /**
     * SQL 查询预览
     */
    @PostMapping("/data-preview/query")
    public ApiResponse<List<Map<String, Object>>> executeQuery(@RequestBody @Valid DataPreviewQueryRequest request) {
        // sql 非空校验已由 @NotBlank 完成
        String sql = request.getSql();
        List<Map<String, Object>> rows = dataPreviewService.executeQuery(sql);
        return ApiResponse.success(rows);
    }
}
