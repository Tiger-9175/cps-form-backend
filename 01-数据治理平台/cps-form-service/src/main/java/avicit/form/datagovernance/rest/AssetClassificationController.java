package avicit.form.datagovernance.rest;

import avicit.form.datagovernance.common.ApiResponse;
import avicit.form.datagovernance.dto.AssetBatchClassifyRequest;
import avicit.form.datagovernance.entity.AssetTag;
import avicit.form.datagovernance.service.IAssetClassificationService;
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
import java.util.List;

/**
 * 资产分级打标 Controller
 *
 * <p>提供对业务对象的批量分级打标、标签列表查询、标签新增与删除接口。</p>
 *
 * <p><b>路径前缀</b>：/api/form/asset-classification</p>
 *
 * <p>所有写操作入参使用强类型 DTO/实体 + {@link Valid} 校验。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-31
 */
@RestController
@RequestMapping("/api/form")
public class AssetClassificationController {

    @Autowired
    private IAssetClassificationService assetClassificationService;

    /**
     * 批量分级打标
     * POST /api/form/asset-classification/batch-apply
     *
     * @param request 批量分级打标请求 DTO
     * @return 成功处理的业务对象数量
     */
    @PostMapping("/asset-classification/batch-apply")
    public ApiResponse<?> batchApply(@RequestBody @Valid AssetBatchClassifyRequest request) {
        try {
            int count = assetClassificationService.batchApply(request);
            return ApiResponse.success(count, "批量分级打标成功，处理对象数：" + count);
        } catch (Exception e) {
            return ApiResponse.fail(e.getMessage());
        }
    }

    /**
     * 获取标签列表（支持按类型筛选）
     * GET /api/form/asset-classification/tags
     *
     * @param type 标签类型：business/security/domain/custom（可选）
     * @return 标签列表
     */
    @GetMapping("/asset-classification/tags")
    public ApiResponse<?> getTags(@RequestParam(required = false) String type) {
        try {
            List<AssetTag> data = assetClassificationService.getTagsByType(type);
            return ApiResponse.success(data);
        } catch (Exception e) {
            return ApiResponse.fail(e.getMessage());
        }
    }

    /**
     * 新增标签
     * POST /api/form/asset-classification/tag
     *
     * @param tag 标签实体
     * @return 新建后的标签（含主键）
     */
    @PostMapping("/asset-classification/tag")
    public ApiResponse<?> addTag(@RequestBody @Valid AssetTag tag) {
        try {
            AssetTag data = assetClassificationService.addTag(tag);
            return ApiResponse.success(data, "新增标签成功");
        } catch (Exception e) {
            return ApiResponse.fail(e.getMessage());
        }
    }

    /**
     * 删除标签
     * DELETE /api/form/asset-classification/tag/{id}
     *
     * @param id 标签ID
     * @return 操作结果
     */
    @DeleteMapping("/asset-classification/tag/{id}")
    public ApiResponse<?> removeTag(@PathVariable Long id) {
        try {
            boolean deleted = assetClassificationService.removeTag(id);
            if (deleted) {
                return ApiResponse.success("删除标签成功");
            }
            return ApiResponse.fail("标签不存在，无法删除");
        } catch (Exception e) {
            return ApiResponse.fail(e.getMessage());
        }
    }
}
