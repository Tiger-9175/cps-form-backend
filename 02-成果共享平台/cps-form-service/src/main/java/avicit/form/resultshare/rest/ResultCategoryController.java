package avicit.form.resultshare.rest;

import avicit.form.resultshare.common.ApiResponse;
import avicit.form.resultshare.dto.ResultCategoryCreateRequest;
import avicit.form.resultshare.dto.ResultCategoryResponse;
import avicit.form.resultshare.dto.ResultCategoryUpdateRequest;
import avicit.form.resultshare.service.IResultCategoryService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 成果种类（分类树）接口（对应 §7.1 #1–7）。
 *
 * @author resultshare Team
 * @since 2026-09-23
 */
@RestController
@RequestMapping("/api/form/result-category")
public class ResultCategoryController {

    @Autowired
    private IResultCategoryService categoryService;

    /** #1 三层树 */
    @GetMapping("/tree")
    public ApiResponse<List<ResultCategoryResponse>> tree() {
        return ApiResponse.success(categoryService.tree());
    }

    /** #2 扁平列表 */
    @GetMapping("/list")
    public ApiResponse<List<ResultCategoryResponse>> list() {
        return ApiResponse.success(categoryService.listAll());
    }

    /** #7 枚举码表（供前端渲染） */
    @GetMapping("/config")
    public ApiResponse<Map<String, Object>> config() {
        Map<String, Object> cfg = new LinkedHashMap<String, Object>();
        cfg.put("levels", Arrays.asList(1, 2, 3));
        cfg.put("statusOptions", Arrays.asList("ENABLED", "DISABLED"));
        cfg.put("canHoldDataOptions", Arrays.asList("1", "0"));
        cfg.put("recordStatusOptions", Arrays.asList("DRAFT", "PUBLISHED", "UNPUBLISHED"));
        cfg.put("optionsSourceOptions", Arrays.asList("NONE", "STATIC", "DICT"));
        cfg.put("filterOps", Arrays.asList("EQ", "LIKE", "IN", "BETWEEN", "GT", "LT"));
        List<Map<String, Object>> fieldTypes = new ArrayList<Map<String, Object>>();
        for (avicit.form.resultshare.dto.FieldTypeEnum t
                : avicit.form.resultshare.dto.FieldTypeEnum.values()) {
            Map<String, Object> item = new LinkedHashMap<String, Object>();
            item.put("code", t.getCode());
            item.put("label", t.getLabel());
            fieldTypes.add(item);
        }
        cfg.put("fieldTypes", fieldTypes);
        return ApiResponse.success(cfg);
    }

    /** #3 详情 */
    @GetMapping("/{id}")
    public ApiResponse<ResultCategoryResponse> detail(@PathVariable Long id) {
        return ApiResponse.success(categoryService.detail(id));
    }

    /** #4 新增 */
    @PostMapping
    public ApiResponse<ResultCategoryResponse> create(@RequestBody ResultCategoryCreateRequest request) {
        Long id = categoryService.create(request);
        return ApiResponse.success(categoryService.detail(id), "创建成功");
    }

    /** #5 编辑（categoryCode 不可改） */
    @PutMapping("/{id}")
    public ApiResponse<?> update(@PathVariable Long id, @RequestBody ResultCategoryUpdateRequest request) {
        return categoryService.update(id, request) ? ApiResponse.success("更新成功") : ApiResponse.fail("更新失败");
    }

    /** #6 删除（预置禁删/有子节点或成果则拒） */
    @DeleteMapping("/{id}")
    public ApiResponse<?> delete(@PathVariable Long id) {
        return categoryService.delete(id) ? ApiResponse.success("删除成功") : ApiResponse.fail("删除失败");
    }
}
