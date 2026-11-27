package avicit.form.annotation.rest;

import avicit.form.annotation.common.ApiResponse;
import avicit.form.annotation.common.PageResult;
import avicit.form.annotation.dto.QcReviewRequest;
import avicit.form.annotation.entity.AnQcRecord;
import avicit.form.annotation.entity.AnTaskItem;
import avicit.form.annotation.service.QcService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/** 质检中心接口。 */
@RestController
@RequestMapping("/api/form/annotation/qc")
public class QcController {

    @Autowired
    private QcService qcService;

    @GetMapping("/pending")
    public ApiResponse<PageResult<AnTaskItem>> pending(
            @RequestParam(required = false) Long taskId,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer pageNum,
            @RequestParam(required = false) Integer pageSize) {
        return ApiResponse.page(qcService.pending(taskId, keyword, pageNum, pageSize));
    }

    @GetMapping("/stats")
    public ApiResponse<Map<String, Object>> stats() {
        return ApiResponse.success(qcService.stats());
    }

    @GetMapping("/item/{itemId}")
    public ApiResponse<AnTaskItem> detail(@PathVariable Long itemId) {
        return ApiResponse.success(qcService.detail(itemId));
    }

    @GetMapping("/item/{itemId}/records")
    public ApiResponse<List<AnQcRecord>> records(@PathVariable Long itemId) {
        return ApiResponse.success(qcService.records(itemId));
    }

    @PostMapping("/item/{itemId}/review")
    public ApiResponse<AnTaskItem> review(@PathVariable Long itemId,
                                          @RequestBody QcReviewRequest request) {
        return ApiResponse.success(qcService.review(itemId, request),
                "PASS".equalsIgnoreCase(request.getResult()) ? "已通过" : "已驳回，标注员可返修");
    }
}
