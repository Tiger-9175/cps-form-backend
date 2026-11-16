package avicit.form.resultshare.rest;

import avicit.form.resultshare.common.ApiResponse;
import avicit.form.resultshare.dto.ResultFieldOptionCreateRequest;
import avicit.form.resultshare.dto.ResultFieldOptionResponse;
import avicit.form.resultshare.dto.ResultFieldOptionUpdateRequest;
import avicit.form.resultshare.service.IResultFieldOptionService;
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

import java.util.List;

/**
 * 字段静态枚举选项接口（对应 §7.1 #16–19）。
 *
 * @author resultshare Team
 * @since 2026-09-23
 */
@RestController
@RequestMapping("/api/form/result-field-option")
public class ResultFieldOptionController {

    @Autowired
    private IResultFieldOptionService fieldOptionService;

    /** #16 静态枚举选项 */
    @GetMapping("/list")
    public ApiResponse<List<ResultFieldOptionResponse>> list(@RequestParam(required = false) Long fieldId) {
        return ApiResponse.success(fieldOptionService.options(fieldId));
    }

    /** #17 新增选项 */
    @PostMapping
    public ApiResponse<ResultFieldOptionResponse> create(@RequestBody ResultFieldOptionCreateRequest request) {
        Long id = fieldOptionService.create(request);
        return ApiResponse.success(ResultFieldOptionResponse.from(fieldOptionService.getById(id)), "创建成功");
    }

    /** #18 编辑/停用选项 */
    @PutMapping("/{id}")
    public ApiResponse<?> update(@PathVariable Long id, @RequestBody ResultFieldOptionUpdateRequest request) {
        return fieldOptionService.update(id, request) ? ApiResponse.success("更新成功") : ApiResponse.fail("更新失败");
    }

    /** #19 删除（仅未被引用时） */
    @DeleteMapping("/{id}")
    public ApiResponse<?> delete(@PathVariable Long id) {
        return fieldOptionService.delete(id) ? ApiResponse.success("删除成功") : ApiResponse.fail("删除失败");
    }
}
