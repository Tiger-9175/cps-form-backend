package avicit.form.resultshare.rest;

import avicit.form.resultshare.common.ApiResponse;
import avicit.form.resultshare.dto.ResultDictCreateRequest;
import avicit.form.resultshare.dto.ResultDictItemCreateRequest;
import avicit.form.resultshare.dto.ResultDictItemResponse;
import avicit.form.resultshare.dto.ResultDictResponse;
import avicit.form.resultshare.dto.ResultDictUpdateRequest;
import avicit.form.resultshare.service.IResultDictService;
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
 * 字典接口（对应 §7.1 #35–40）。
 *
 * @author resultshare Team
 * @since 2026-09-23
 */
@RestController
@RequestMapping("/api/form/result-dict")
public class ResultDictController {

    @Autowired
    private IResultDictService dictService;

    /** #35 字典列表 */
    @GetMapping("/list")
    public ApiResponse<List<ResultDictResponse>> list() {
        return ApiResponse.success(dictService.listAll());
    }

    /** #36 字典项（下拉源） */
    @GetMapping("/items")
    public ApiResponse<List<ResultDictItemResponse>> items(@RequestParam String dictCode) {
        return ApiResponse.success(dictService.listByCode(dictCode));
    }

    /** #37 新增字典 */
    @PostMapping
    public ApiResponse<ResultDictResponse> create(@RequestBody ResultDictCreateRequest request) {
        Long id = dictService.create(request);
        return ApiResponse.success(dictService.detail(id), "创建成功");
    }

    /** #38 编辑字典 */
    @PutMapping("/{id}")
    public ApiResponse<?> update(@PathVariable Long id, @RequestBody ResultDictUpdateRequest request) {
        return dictService.update(id, request) ? ApiResponse.success("更新成功") : ApiResponse.fail("更新失败");
    }

    /** #39 新增字典项 */
    @PostMapping("/item")
    public ApiResponse<?> createItem(@RequestBody ResultDictItemCreateRequest request) {
        Long id = dictService.createItem(request);
        return ApiResponse.success("创建成功, id=" + id);
    }

    /** #40 删字典项 */
    @DeleteMapping("/item/{id}")
    public ApiResponse<?> deleteItem(@PathVariable Long id) {
        return dictService.deleteItem(id) ? ApiResponse.success("删除成功") : ApiResponse.fail("删除失败");
    }
}
