package avicit.form.resultshare.rest;

import avicit.form.resultshare.common.ApiPage;
import avicit.form.resultshare.common.ApiResponse;
import avicit.form.resultshare.common.PageResult;
import avicit.form.resultshare.dto.ResultQueryRequest;
import avicit.form.resultshare.service.IResultQueryService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * 成果动态查询接口（对应 §7.1 #26–29，核心接口）。
 *
 * <p>出参为 {@code ApiResponse<PageResult<Map>>}：信封层 {@code total/pageNum/pageSize} 与
 * {@code data.items[].{冗余列, valuesMap, attachCount}}（§7.2）。</p>
 *
 * @author resultshare Team
 * @since 2026-09-23
 */
@RestController
@RequestMapping("/api/form/result-query")
public class ResultQueryController {

    @Autowired
    private IResultQueryService queryService;

    /** #26 动态列表（列+筛选+排序） */
    @PostMapping("/page")
    public ApiResponse<PageResult<Map<String, Object>>> page(@RequestBody ResultQueryRequest request) {
        return ApiPage.of(queryService.pageDynamic(request));
    }

    /** #27 跨类关键词检索 */
    @PostMapping("/search")
    public ApiResponse<PageResult<Map<String, Object>>> search(@RequestBody ResultQueryRequest request) {
        return ApiPage.of(queryService.search(request));
    }

    /** #28 聚合列表（全部成果公共列） */
    @PostMapping("/aggregate")
    public ApiResponse<PageResult<Map<String, Object>>> aggregate(@RequestBody ResultQueryRequest request) {
        return ApiPage.of(queryService.aggregate(request));
    }

    /** #29 取某分类某字段去重值（筛选下拉） */
    @GetMapping("/field-values")
    public ApiResponse<List<Map<String, Object>>> fieldValues(
            @RequestParam(required = false) Long categoryId,
            @RequestParam String fieldKey) {
        return ApiResponse.success(queryService.fieldValues(categoryId, fieldKey));
    }
}
