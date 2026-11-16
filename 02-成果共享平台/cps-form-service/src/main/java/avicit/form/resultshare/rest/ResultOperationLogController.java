package avicit.form.resultshare.rest;

import avicit.form.resultshare.common.ApiPage;
import avicit.form.resultshare.common.ApiResponse;
import avicit.form.resultshare.common.PageQuery;
import avicit.form.resultshare.common.PageResult;
import avicit.form.resultshare.entity.ResultOperationLog;
import avicit.form.resultshare.service.IResultOperationLogService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 操作日志接口（对应 §7.1 #41，P1-06）。
 *
 * @author resultshare Team
 * @since 2026-09-23
 */
@RestController
@RequestMapping("/api/form/result-operation-log")
public class ResultOperationLogController {

    @Autowired
    private IResultOperationLogService operationLogService;

    /** #41 操作日志分页 */
    @GetMapping("/page")
    public ApiResponse<PageResult<ResultOperationLog>> page(@ModelAttribute PageQuery pageQuery) {
        return ApiPage.of(operationLogService.page(pageQuery.getPageNum(), pageQuery.getPageSize()));
    }
}
