package avicit.form.dataproduct.settlement.api;

import avicit.form.dataproduct.common.api.DpApiResponse;
import avicit.form.dataproduct.common.api.DpPageResult;
import avicit.form.dataproduct.common.context.DpRequestContext;
import avicit.form.dataproduct.settlement.application.DpSettlementService;
import avicit.form.dataproduct.settlement.domain.DpPointAccount;
import avicit.form.dataproduct.settlement.domain.DpPointLog;
import avicit.form.dataproduct.settlement.domain.DpSettlement;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/** 积分与结算接口。 */
@RestController
public class DpSettlementController {

    @Autowired
    private DpSettlementService settlementService;

    @GetMapping("/api/form/dp/points/mine")
    public DpApiResponse<DpPointAccount> myAccount() {
        return DpApiResponse.success(settlementService.myAccount());
    }

    @GetMapping("/api/form/dp/points/logs")
    public DpApiResponse<DpPageResult<DpPointLog>> myLogs(
            @RequestParam(required = false) Integer pageNum,
            @RequestParam(required = false) Integer pageSize) {
        return DpApiResponse.success(settlementService.myLogs(pageNum, pageSize));
    }

    @GetMapping("/api/form/dp/settlements")
    public DpApiResponse<DpPageResult<DpSettlement>> page(
            @RequestParam(required = false) String userId,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Integer pageNum,
            @RequestParam(required = false) Integer pageSize) {
        return DpApiResponse.success(settlementService.page(userId, status, pageNum, pageSize));
    }

    @PostMapping("/api/form/dp/settlements")
    public DpApiResponse<Map<String, Object>> create(@RequestBody(required = false) Map<String, String> request) {
        DpRequestContext.requireAdmin();
        String start = request == null ? null : request.get("periodStart");
        String end = request == null ? null : request.get("periodEnd");
        int created = settlementService.create(start, end);
        Map<String, Object> result = new java.util.LinkedHashMap<String, Object>();
        result.put("created", created);
        return DpApiResponse.success(result, "已生成 " + created + " 张结算单");
    }

    @PostMapping("/api/form/dp/settlements/{id}/pay")
    public DpApiResponse<DpSettlement> pay(@PathVariable Long id) {
        DpRequestContext.requireAdmin();
        return DpApiResponse.success(settlementService.pay(id), "已标记发放");
    }

    @GetMapping("/api/form/dp/settlements/{id}/items")
    public DpApiResponse<List<Map<String, Object>>> items(@PathVariable Long id) {
        return DpApiResponse.success(settlementService.items(id));
    }
}
