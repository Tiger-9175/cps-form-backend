package avicit.form.datagovernance.rest;

import avicit.form.datagovernance.common.ApiResponse;
import avicit.form.datagovernance.common.PageResult;
import avicit.form.datagovernance.dto.BusinessTermCreateRequest;
import avicit.form.datagovernance.dto.BusinessTermUpdateRequest;
import avicit.form.datagovernance.entity.BusinessTerm;
import avicit.form.datagovernance.service.BusinessTermService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;
import java.util.List;
import java.util.Map;

/**
 * 业务术语管理 Controller
 *
 * <p><b>迁移说明（P3-4）</b>：addTerm/updateTerm 入参由 Map 替换为
 * {@link BusinessTermCreateRequest}/{@link BusinessTermUpdateRequest}，
 * 添加 @Valid 校验。</p>
 *
 * <p><b>规范化整改</b>：Controller 直接调用 Service 的 DTO 重载方法，
 * 移除 Controller 内的 DTO→Map 转换代码及 dtoToMap 私有方法。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-21
 */
@RestController
@RequestMapping("/api/form")
public class BusinessTermController {

    @Autowired
    private BusinessTermService businessTermService;

    /**
     * 分页查询术语列表
     */
    @GetMapping("/business-term/list")
    public ApiResponse<List<BusinessTerm>> getTermList(@RequestParam Map<String, Object> pageQuery) {
        PageResult<BusinessTerm> pageData = businessTermService.getTermList(pageQuery);
        return ApiResponse.page(pageData.getList(), (int) pageData.getTotal(), pageData.getPageNum(), pageData.getPageSize());
    }

    /**
     * 获取术语详情
     */
    @GetMapping("/business-term/{id}")
    public ApiResponse<BusinessTerm> getTermDetail(@PathVariable Long id) {
        return ApiResponse.success(businessTermService.getTermDetail(id));
    }

    /**
     * 审核通过术语
     */
    @PutMapping("/business-term/{id}/approve")
    public ApiResponse<?> approveTerm(@PathVariable Long id) {
        businessTermService.approveTerm(id);
        return ApiResponse.success("审核通过");
    }

    /**
     * 驳回术语
     */
    @PutMapping("/business-term/{id}/reject")
    public ApiResponse<?> rejectTerm(@PathVariable Long id) {
        businessTermService.rejectTerm(id);
        return ApiResponse.success("已驳回");
    }

    /**
     * 添加术语
     * <p>P3-4：入参由 Map 替换为 {@link BusinessTermCreateRequest}，添加 @Valid 校验</p>
     * <p>规范化整改：直接调用 Service 的 DTO 重载方法，移除 Controller 内的 DTO→Map 转换</p>
     */
    @PostMapping("/business-term")
    public ApiResponse<?> addTerm(@RequestBody @Valid BusinessTermCreateRequest request) {
        businessTermService.addTerm(request);
        return ApiResponse.success("添加成功");
    }

    /**
     * 修改术语
     * <p>P3-4：入参由 Map 替换为 {@link BusinessTermUpdateRequest}，添加 @Valid 校验</p>
     * <p>规范化整改：直接调用 Service 的 DTO 重载方法（含 path id），移除 Controller 内的 DTO→Map 转换</p>
     */
    @PutMapping("/business-term/{id}")
    public ApiResponse<?> updateTerm(@PathVariable Long id, @RequestBody @Valid BusinessTermUpdateRequest request) {
        businessTermService.updateTerm(id, request);
        return ApiResponse.success("修改成功");
    }

    /**
     * 删除术语
     */
    @DeleteMapping("/business-term/{id}")
    public ApiResponse<?> deleteTerm(@PathVariable Long id) {
        businessTermService.deleteTerm(id);
        return ApiResponse.success("删除成功");
    }
}
