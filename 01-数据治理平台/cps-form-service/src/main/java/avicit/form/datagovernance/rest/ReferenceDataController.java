package avicit.form.datagovernance.rest;

import avicit.form.datagovernance.common.ApiResponse;
import avicit.form.datagovernance.common.PageResult;
import avicit.form.datagovernance.entity.ReferenceDict;
import avicit.form.datagovernance.entity.ReferenceValue;
import avicit.form.datagovernance.service.ReferenceDataService;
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
import java.util.Map;

/**
 * 参考数据管理 Controller（码表 + 码值）
 *
 * @author datagovernance Team
 * @since 2026-08-19
 */
@RestController
@RequestMapping("/api/form")
public class ReferenceDataController {

    @Autowired
    private ReferenceDataService referenceDataService;

    // ==================== 码表 ====================

    /** 分页查询码表列表 */
    @GetMapping("/reference-dict/list")
    public ApiResponse<List<ReferenceDict>> getDictList(@RequestParam Map<String, Object> pageQuery) {
        PageResult<ReferenceDict> page = referenceDataService.getDictList(pageQuery);
        return ApiResponse.page(page.getList(), (int) page.getTotal(), page.getPageNum(), page.getPageSize());
    }

    /** 获取码表详情 */
    @GetMapping("/reference-dict/{id}")
    public ApiResponse<ReferenceDict> getDictDetail(@PathVariable Long id) {
        return ApiResponse.success(referenceDataService.getDictDetail(id));
    }

    /** 新增码表 */
    @PostMapping("/reference-dict")
    public ApiResponse<?> addDict(@RequestBody ReferenceDict dict) {
        referenceDataService.addDict(dict);
        return ApiResponse.success("添加成功");
    }

    /** 更新码表 */
    @PutMapping("/reference-dict/{id}")
    public ApiResponse<?> updateDict(@PathVariable Long id, @RequestBody ReferenceDict dict) {
        referenceDataService.updateDict(id, dict);
        return ApiResponse.success("修改成功");
    }

    /** 删除码表 */
    @DeleteMapping("/reference-dict/{id}")
    public ApiResponse<?> deleteDict(@PathVariable Long id) {
        referenceDataService.deleteDict(id);
        return ApiResponse.success("删除成功");
    }

    // ==================== 码值 ====================

    /** 查询码表下码值列表 */
    @GetMapping("/reference-value/list")
    public ApiResponse<List<ReferenceValue>> getValueList(@RequestParam Long dictId) {
        return ApiResponse.success(referenceDataService.getValueList(dictId));
    }

    /** 获取码值详情 */
    @GetMapping("/reference-value/{id}")
    public ApiResponse<ReferenceValue> getValueDetail(@PathVariable Long id) {
        return ApiResponse.success(referenceDataService.getValueDetail(id));
    }

    /** 新增码值 */
    @PostMapping("/reference-value")
    public ApiResponse<?> addValue(@RequestBody ReferenceValue value) {
        referenceDataService.addValue(value);
        return ApiResponse.success("添加成功");
    }

    /** 更新码值 */
    @PutMapping("/reference-value/{id}")
    public ApiResponse<?> updateValue(@PathVariable Long id, @RequestBody ReferenceValue value) {
        referenceDataService.updateValue(id, value);
        return ApiResponse.success("修改成功");
    }

    /** 删除码值 */
    @DeleteMapping("/reference-value/{id}")
    public ApiResponse<?> deleteValue(@PathVariable Long id) {
        referenceDataService.deleteValue(id);
        return ApiResponse.success("删除成功");
    }
}
