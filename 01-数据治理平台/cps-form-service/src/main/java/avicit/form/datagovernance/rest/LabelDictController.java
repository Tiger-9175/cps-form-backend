package avicit.form.datagovernance.rest;

import avicit.form.datagovernance.common.ApiResponse;
import avicit.form.datagovernance.entity.LabelDictAssetCategory;
import avicit.form.datagovernance.entity.LabelDictLayerType;
import avicit.form.datagovernance.entity.LabelDictSecurity;
import avicit.form.datagovernance.service.LabelDictService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 标签字典管理控制器
 *
 * <p>统一入口，提供三套标签体系的字典 CRUD 和查询接口：
 * <ul>
 *   <li>资产分类字典（/api/form/label-dict/asset-category）</li>
 *   <li>安全分级字典（/api/form/label-dict/security）</li>
 *   <li>数仓分层字典（/api/form/label-dict/layer-type）</li>
 *   <li>统一选项加载（/api/form/label-dict/options）</li>
 * </ul></p>
 *
 * @author datagovernance Team
 * @since 2026-08-01
 */
@RestController
@RequestMapping("/api/form/label-dict")
public class LabelDictController {

    @Autowired
    private LabelDictService labelDictService;

    // ====== 统一选项加载（供 TableMetaManageView 一次性获取） ======

    /**
     * 获取所有启用的标签选项
     * GET /api/form/label-dict/options
     *
     * @return { assetCategories, securityCategories, securityLevels, layerTypes }
     */
    @GetMapping("/options")
    public ApiResponse<Map<String, Object>> getAllOptions() {
        return ApiResponse.success(labelDictService.getAllEnabledOptions());
    }

    // ====== 资产分类 ======

    /** @deprecated V5.1：资产分类字典已迁移到 ASSET_CATEGORY 三级目录树，请使用 /api/form/asset-category/* */
    @Deprecated
    @GetMapping("/asset-category")
    public ApiResponse<List<LabelDictAssetCategory>> getAssetCategories(
            @RequestParam(required = false, defaultValue = "false") boolean enabledOnly) {
        if (enabledOnly) {
            return ApiResponse.success(labelDictService.getEnabledAssetCategories());
        }
        return ApiResponse.success(labelDictService.getAllAssetCategories());
    }

    /** @deprecated V5.1：资产分类字典已迁移到 ASSET_CATEGORY 三级目录树，请使用 /api/form/asset-category/* */
    @Deprecated
    @PostMapping("/asset-category")
    public ApiResponse<?> createAssetCategory(@RequestBody LabelDictAssetCategory entity) {
        labelDictService.createAssetCategory(entity);
        return ApiResponse.success("新增成功");
    }

    /** @deprecated V5.1：资产分类字典已迁移到 ASSET_CATEGORY 三级目录树，请使用 /api/form/asset-category/* */
    @Deprecated
    @PutMapping("/asset-category/{id}")
    public ApiResponse<?> updateAssetCategory(@PathVariable Long id, @RequestBody LabelDictAssetCategory entity) {
        entity.setId(id);
        labelDictService.updateAssetCategory(entity);
        return ApiResponse.success("更新成功");
    }

    /** @deprecated V5.1：资产分类字典已迁移到 ASSET_CATEGORY 三级目录树，请使用 /api/form/asset-category/* */
    @Deprecated
    @DeleteMapping("/asset-category/{id}")
    public ApiResponse<?> deleteAssetCategory(@PathVariable Long id) {
        labelDictService.deleteAssetCategory(id);
        return ApiResponse.success("删除成功");
    }

    // ====== 安全分级 ======

    @GetMapping("/security")
    public ApiResponse<List<LabelDictSecurity>> getSecurity(
            @RequestParam(required = false) String levelType,
            @RequestParam(required = false, defaultValue = "false") boolean enabledOnly) {
        if (levelType != null && !levelType.isEmpty()) {
            return ApiResponse.success(labelDictService.getSecurityByLevelType(levelType));
        }
        if (enabledOnly) {
            return ApiResponse.success(labelDictService.getEnabledSecurity());
        }
        return ApiResponse.success(labelDictService.getAllSecurity());
    }

    @PostMapping("/security")
    public ApiResponse<?> createSecurity(@RequestBody LabelDictSecurity entity) {
        labelDictService.createSecurity(entity);
        return ApiResponse.success("新增成功");
    }

    @PutMapping("/security/{id}")
    public ApiResponse<?> updateSecurity(@PathVariable Long id, @RequestBody LabelDictSecurity entity) {
        entity.setId(id);
        labelDictService.updateSecurity(entity);
        return ApiResponse.success("更新成功");
    }

    @DeleteMapping("/security/{id}")
    public ApiResponse<?> deleteSecurity(@PathVariable Long id) {
        labelDictService.deleteSecurity(id);
        return ApiResponse.success("删除成功");
    }

    // ====== 数仓分层 ======

    @GetMapping("/layer-type")
    public ApiResponse<List<LabelDictLayerType>> getLayerTypes(
            @RequestParam(required = false, defaultValue = "false") boolean enabledOnly) {
        if (enabledOnly) {
            return ApiResponse.success(labelDictService.getEnabledLayerTypes());
        }
        return ApiResponse.success(labelDictService.getAllLayerTypes());
    }

    @PostMapping("/layer-type")
    public ApiResponse<?> createLayerType(@RequestBody LabelDictLayerType entity) {
        labelDictService.createLayerType(entity);
        return ApiResponse.success("新增成功");
    }

    @PutMapping("/layer-type/{id}")
    public ApiResponse<?> updateLayerType(@PathVariable Long id, @RequestBody LabelDictLayerType entity) {
        entity.setId(id);
        labelDictService.updateLayerType(entity);
        return ApiResponse.success("更新成功");
    }

    @DeleteMapping("/layer-type/{id}")
    public ApiResponse<?> deleteLayerType(@PathVariable Long id) {
        labelDictService.deleteLayerType(id);
        return ApiResponse.success("删除成功");
    }
}
