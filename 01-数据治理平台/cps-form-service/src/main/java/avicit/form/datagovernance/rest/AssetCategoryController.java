package avicit.form.datagovernance.rest;

import avicit.form.datagovernance.common.ApiResponse;
import avicit.form.datagovernance.entity.AssetCategory;
import avicit.form.datagovernance.service.AssetCategoryService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 资产分类目录树 REST 接口
 *
 * <p>GB/T 47949 三级分类目录管理，供资产目录模块打标使用。</p>
 *
 * @author datagovernance Team
 * @since 2026-08-01
 */
@RestController
@RequestMapping("/api/form/asset-category")
public class AssetCategoryController {

    @Autowired
    private AssetCategoryService assetCategoryService;

    /** 获取分类树（仅启用） */
    @GetMapping("/tree")
    public ApiResponse<List<AssetCategory>> getTree(@RequestParam(defaultValue = "true") boolean enabledOnly) {
        List<AssetCategory> tree = enabledOnly
                ? assetCategoryService.getEnabledTree()
                : assetCategoryService.getAllTree();
        return ApiResponse.success(tree);
    }

    /** 获取扁平列表（仅启用） */
    @GetMapping
    public ApiResponse<List<AssetCategory>> getList(@RequestParam(defaultValue = "true") boolean enabledOnly) {
        List<AssetCategory> list = enabledOnly
                ? assetCategoryService.getEnabled()
                : assetCategoryService.getAll();
        return ApiResponse.success(list);
    }

    /** 按ID查询 */
    @GetMapping("/{id}")
    public ApiResponse<AssetCategory> getById(@PathVariable Long id) {
        return ApiResponse.success(assetCategoryService.getById(id));
    }

    /** 按 code 查询 */
    @GetMapping("/code/{code}")
    public ApiResponse<AssetCategory> getByCode(@PathVariable String code) {
        return ApiResponse.success(assetCategoryService.getByCode(code));
    }

    /** 新增 */
    @PostMapping
    public ApiResponse<?> create(@RequestBody AssetCategory entity) {
        try {
            assetCategoryService.create(entity);
            return ApiResponse.success("新增成功");
        } catch (RuntimeException e) {
            return ApiResponse.fail(e.getMessage());
        }
    }

    /** 更新 */
    @PutMapping("/{id}")
    public ApiResponse<?> update(@PathVariable Long id, @RequestBody AssetCategory entity) {
        try {
            entity.setId(id);
            assetCategoryService.update(entity);
            return ApiResponse.success("更新成功");
        } catch (RuntimeException e) {
            return ApiResponse.fail(e.getMessage());
        }
    }

    /** 删除 */
    @DeleteMapping("/{id}")
    public ApiResponse<?> delete(@PathVariable Long id) {
        try {
            assetCategoryService.delete(id);
            return ApiResponse.success("删除成功");
        } catch (RuntimeException e) {
            return ApiResponse.fail(e.getMessage());
        }
    }
}
