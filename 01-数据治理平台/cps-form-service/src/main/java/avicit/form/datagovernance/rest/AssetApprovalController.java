package avicit.form.datagovernance.rest;

import avicit.form.datagovernance.common.ApiResponse;
import avicit.form.datagovernance.common.PageResult;
import avicit.form.datagovernance.dto.AssetApprovalRequest;
import avicit.form.datagovernance.entity.AssetApproval;
import avicit.form.datagovernance.service.IAssetApprovalService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;

/**
 * 资产审批 Controller
 *
 * <p>提供资产审批单的待办/全量分页查询、提交申请与审批操作接口。</p>
 *
 * <p><b>路径前缀</b>：/api/form/asset-approval</p>
 *
 * <p>所有写操作入参使用强类型 DTO/实体 + {@link Valid} 校验。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-31
 */
@RestController
@RequestMapping("/api/form")
public class AssetApprovalController {

    @Autowired
    private IAssetApprovalService assetApprovalService;

    /**
     * 查询我的待办审批单（分页）
     * GET /api/form/asset-approval/todo
     *
     * @param approverUserId 审批人用户ID
     * @param pageNum        当前页码
     * @param pageSize       每页条数
     * @return 分页列表
     */
    @GetMapping("/asset-approval/todo")
    public ApiResponse<?> getTodo(@RequestParam Long approverUserId,
                                  @RequestParam(defaultValue = "1") Integer pageNum,
                                  @RequestParam(defaultValue = "20") Integer pageSize) {
        try {
            PageResult<AssetApproval> pr = assetApprovalService.getTodo(approverUserId, pageNum, pageSize);
            return ApiResponse.page(pr.getItems(), (int) pr.getTotal(), pr.getPageNum(), pr.getPageSize());
        } catch (Exception e) {
            return ApiResponse.fail(e.getMessage());
        }
    }

    /**
     * 查询全部审批单（分页）
     * GET /api/form/asset-approval/all
     *
     * @param pageNum  当前页码
     * @param pageSize 每页条数
     * @return 分页列表
     */
    @GetMapping("/asset-approval/all")
    public ApiResponse<?> getAll(@RequestParam(defaultValue = "1") Integer pageNum,
                                @RequestParam(defaultValue = "20") Integer pageSize) {
        try {
            PageResult<AssetApproval> pr = assetApprovalService.getAll(pageNum, pageSize);
            return ApiResponse.page(pr.getItems(), (int) pr.getTotal(), pr.getPageNum(), pr.getPageSize());
        } catch (Exception e) {
            return ApiResponse.fail(e.getMessage());
        }
    }

    /**
     * 提交资产审批申请
     * POST /api/form/asset-approval/submit
     *
     * @param approval 审批单实体（含申请人、业务对象、审批类型等）
     * @return 新建后的审批单（含主键）
     */
    @PostMapping("/asset-approval/submit")
    public ApiResponse<?> submit(@RequestBody @Valid AssetApproval approval) {
        try {
            AssetApproval data = assetApprovalService.submit(approval);
            return ApiResponse.success(data, "提交成功");
        } catch (Exception e) {
            return ApiResponse.fail(e.getMessage());
        }
    }

    /**
     * 审批操作（通过/驳回）
     * POST /api/form/asset-approval/{id}/approve
     *
     * @param id      审批单主键
     * @param request 审批请求 DTO（含 action、comment）
     * @return 审批后的审批单
     */
    @PostMapping("/asset-approval/{id}/approve")
    public ApiResponse<?> approve(@PathVariable Long id, @RequestBody @Valid AssetApprovalRequest request) {
        try {
            AssetApproval data = assetApprovalService.approve(id, request);
            return ApiResponse.success(data, "审批操作成功");
        } catch (Exception e) {
            return ApiResponse.fail(e.getMessage());
        }
    }
}
