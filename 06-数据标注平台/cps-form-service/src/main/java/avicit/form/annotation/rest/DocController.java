package avicit.form.annotation.rest;

import avicit.form.annotation.common.ApiResponse;
import avicit.form.annotation.service.DocParseService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/** 文档预览接口：xlsx 单元格网格 / PDF 分页文本。 */
@RestController
@RequestMapping("/api/form/annotation/doc")
public class DocController {

    @Autowired
    private DocParseService docParseService;

    @GetMapping("/item/{itemId}")
    public ApiResponse<Map<String, Object>> parse(@PathVariable Long itemId) {
        return ApiResponse.success(docParseService.parse(itemId));
    }
}
