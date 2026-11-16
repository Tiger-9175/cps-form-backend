package avicit.form.resultshare.rest;

import avicit.form.resultshare.common.ApiResponse;
import avicit.form.resultshare.dto.FieldInheritRequest;
import avicit.form.resultshare.dto.FieldTypeChangeRequest;
import avicit.form.resultshare.dto.ResultFieldDefCreateRequest;
import avicit.form.resultshare.dto.ResultFieldDefResponse;
import avicit.form.resultshare.dto.ResultFieldDefUpdateRequest;
import avicit.form.resultshare.dto.SortOrderRequest;
import avicit.form.resultshare.dto.StatusUpdateRequest;
import avicit.form.resultshare.service.IResultFieldDefService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * 字段定义接口（对应 §7.1 #8–15）。
 *
 * @author resultshare Team
 * @since 2026-09-23
 */
@RestController
@RequestMapping("/api/form/result-field-def")
public class ResultFieldDefController {

    @Autowired
    private IResultFieldDefService fieldDefService;

    /** #8 某分类字段定义 */
    @GetMapping("/list")
    public ApiResponse<List<ResultFieldDefResponse>> list(@RequestParam(required = false) Long categoryId) {
        return ApiResponse.success(fieldDefService.listByCategory(categoryId));
    }

    /** #9 详情 */
    @GetMapping("/{id}")
    public ApiResponse<ResultFieldDefResponse> detail(@PathVariable Long id) {
        return ApiResponse.success(fieldDefService.detail(id));
    }

    /** #10 新增（生成 fieldKey） */
    @PostMapping
    public ApiResponse<ResultFieldDefResponse> create(@RequestBody ResultFieldDefCreateRequest request) {
        Long id = fieldDefService.create(request);
        return ApiResponse.success(fieldDefService.detail(id), "创建成功");
    }

    /** #11 编辑（fieldKey 不可改） */
    @PutMapping("/{id}")
    public ApiResponse<?> update(@PathVariable Long id, @RequestBody ResultFieldDefUpdateRequest request) {
        return fieldDefService.update(id, request) ? ApiResponse.success("更新成功") : ApiResponse.fail("更新失败");
    }

    /** #12 上架/停用（墓碑） */
    @PutMapping("/{id}/status")
    public ApiResponse<?> status(@PathVariable Long id, @RequestBody StatusUpdateRequest request) {
        return fieldDefService.updateStatus(id, request.getStatus())
                ? ApiResponse.success("操作成功") : ApiResponse.fail("操作失败");
    }

    /** #13 批量排序 */
    @PutMapping("/sort")
    public ApiResponse<?> sort(@RequestBody SortOrderRequest request) {
        int affected = fieldDefService.sort(request.getIds());
        return ApiResponse.success("已调整 " + affected + " 项");
    }

    /** #14 从父节点继承字段 */
    @PostMapping("/inherit")
    public ApiResponse<?> inherit(@RequestBody FieldInheritRequest request) {
        int copied = fieldDefService.inherit(request.getCategoryId(), request.getFromCategoryId());
        return ApiResponse.success("已继承 " + copied + " 个字段");
    }

    /** #15 改类型（三步走） */
    @PutMapping("/{id}/type")
    public ApiResponse<Map<String, Object>> changeType(@PathVariable Long id,
                                                       @RequestBody FieldTypeChangeRequest request) {
        boolean confirm = Boolean.TRUE.equals(request.getConfirm());
        return ApiResponse.success(fieldDefService.changeType(id, request.getFieldType(), confirm));
    }
}
