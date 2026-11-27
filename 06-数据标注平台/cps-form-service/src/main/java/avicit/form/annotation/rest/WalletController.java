package avicit.form.annotation.rest;

import avicit.form.annotation.common.ApiResponse;
import avicit.form.annotation.common.PageResult;
import avicit.form.annotation.entity.AnPointLog;
import avicit.form.annotation.entity.AnSettlement;
import avicit.form.annotation.service.WalletService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/** 我的积分接口（业务端）。 */
@RestController
@RequestMapping("/api/form/annotation/wallet")
public class WalletController {

    @Autowired
    private WalletService walletService;

    @GetMapping("/account")
    public ApiResponse<Map<String, Object>> account() {
        return ApiResponse.success(walletService.account());
    }

    @GetMapping("/logs")
    public ApiResponse<PageResult<AnPointLog>> logs(
            @RequestParam(required = false) String changeType,
            @RequestParam(required = false) Integer pageNum,
            @RequestParam(required = false) Integer pageSize) {
        return ApiResponse.page(walletService.logs(changeType, pageNum, pageSize));
    }

    @GetMapping("/settlements")
    public ApiResponse<PageResult<AnSettlement>> settlements(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Integer pageNum,
            @RequestParam(required = false) Integer pageSize) {
        return ApiResponse.page(walletService.settlements(status, pageNum, pageSize));
    }
}
