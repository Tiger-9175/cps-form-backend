package avicit.form.datagovernance.rest;

import avicit.form.datagovernance.common.ApiResponse;
import avicit.form.datagovernance.common.PageResult;
import avicit.form.datagovernance.dto.AssetOwnershipCreateRequest;
import avicit.form.datagovernance.entity.AssetOwnership;
import avicit.form.datagovernance.service.IAssetOwnershipService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;

/**
 * 资产权属 Controller
 *
 * <p>提供资产权属的列表分页、按业务对象查询、登记与更新接口。</p>
 *
 * <p><b>路径前缀</b>：/api/form/asset-ownership</p>
 *
 * <p>所有写操作入参使用强类型 DTO + {@link Valid} 校验。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-31
 */
@RestController
@RequestMapping("/api/form")
public class AssetOwnershipController {

    @Autowired
    private IAssetOwnershipService assetOwnershipService;

    /**
     * 权属列表分页查询
     * GET /api/form/asset-ownership/list
     *
     * @param pageNum  当前页码
     * @param pageSize 每页条数
     * @return 分页列表
     */
    @GetMapping("/asset-ownership/list")
    public ApiResponse<?> list(@RequestParam(defaultValue = "1") Integer pageNum,
                               @RequestParam(defaultValue = "20") Integer pageSize) {
        try {
            PageResult<AssetOwnership> pr = assetOwnershipService.list(pageNum, pageSize);
            return ApiResponse.page(pr.getItems(), (int) pr.getTotal(), pr.getPageNum(), pr.getPageSize());
        } catch (Exception e) {
            return ApiResponse.fail(e.getMessage());
        }
    }

    /**
     * 按业务对象ID查询权属信息
     * GET /api/form/asset-ownership/{businessObjectId}
     *
     * @param businessObjectId 业务对象ID
     * @return 权属信息（不存在时 data 为 null）
     */
    @GetMapping("/asset-ownership/{businessObjectId}")
    public ApiResponse<?> getByBusinessObjectId(@PathVariable Long businessObjectId) {
        try {
            AssetOwnership data = assetOwnershipService.getByBusinessObjectId(businessObjectId);
            return ApiResponse.success(data);
        } catch (Exception e) {
            return ApiResponse.fail(e.getMessage());
        }
    }

    /**
     * 登记资产权属
     * POST /api/form/asset-ownership
     *
     * @param request 权属登记请求 DTO
     * @return 登记后的权属信息（含主键）
     */
    @PostMapping("/asset-ownership")
    public ApiResponse<?> create(@RequestBody @Valid AssetOwnershipCreateRequest request) {
        try {
            AssetOwnership data = assetOwnershipService.create(request);
            return ApiResponse.success(data, "登记成功");
        } catch (Exception e) {
            return ApiResponse.fail(e.getMessage());
        }
    }

    /**
     * 更新资产权属
     * PUT /api/form/asset-ownership/{id}
     *
     * @param id      权属主键
     * @param request 权属登记请求 DTO
     * @return 操作结果
     */
    @PutMapping("/asset-ownership/{id}")
    public ApiResponse<?> update(@PathVariable Long id, @RequestBody @Valid AssetOwnershipCreateRequest request) {
        try {
            assetOwnershipService.update(id, request);
            return ApiResponse.success("修改成功");
        } catch (Exception e) {
            return ApiResponse.fail(e.getMessage());
        }
    }
}
