package avicit.form.annotation.rest;

import avicit.form.annotation.common.ApiResponse;
import avicit.form.annotation.common.PageResult;
import avicit.form.annotation.common.RequestContext;
import avicit.form.annotation.dto.SettlementRequest;
import avicit.form.annotation.entity.AnSettlement;
import avicit.form.annotation.service.SettlementService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/** 结算中心接口（管理端）。 */
@RestController
@RequestMapping("/api/form/annotation/settlement")
public class SettlementController {

    @Autowired
    private SettlementService settlementService;

    @GetMapping("/page")
    public ApiResponse<PageResult<AnSettlement>> page(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String userId,
            @RequestParam(required = false) Integer pageNum,
            @RequestParam(required = false) Integer pageSize) {
        RequestContext.requireAdmin();
        return ApiResponse.page(settlementService.page(status, userId, pageNum, pageSize));
    }

    @GetMapping("/{id}")
    public ApiResponse<Map<String, Object>> detail(@PathVariable Long id) {
        RequestContext.requireAdmin();
        return ApiResponse.success(settlementService.detail(id));
    }

    @PostMapping("/generate")
    public ApiResponse<Map<String, Object>> generate(@RequestBody(required = false) SettlementRequest request) {
        return ApiResponse.success(settlementService.generate(request), "结算单已生成");
    }

    @PostMapping("/{id}/pay")
    public ApiResponse<?> pay(@PathVariable Long id) {
        settlementService.pay(id);
        return ApiResponse.success("已发放，积分余额同步扣减");
    }
}
