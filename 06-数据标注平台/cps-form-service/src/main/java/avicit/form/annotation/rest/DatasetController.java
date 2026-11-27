package avicit.form.annotation.rest;

import avicit.form.annotation.common.ApiResponse;
import avicit.form.annotation.common.PageResult;
import avicit.form.annotation.common.RequestContext;
import avicit.form.annotation.dto.DatasetRequest;
import avicit.form.annotation.dto.TextItemsRequest;
import avicit.form.annotation.entity.AnDataset;
import avicit.form.annotation.entity.AnDatasetItem;
import avicit.form.annotation.service.DatasetService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 数据集与样本接口。 */
@RestController
@RequestMapping("/api/form/annotation/dataset")
public class DatasetController {

    @Autowired
    private DatasetService datasetService;

    @GetMapping("/page")
    public ApiResponse<PageResult<AnDataset>> page(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String dataType,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Integer pageNum,
            @RequestParam(required = false) Integer pageSize) {
        return ApiResponse.page(datasetService.page(keyword, dataType, status, pageNum, pageSize));
    }

    @GetMapping("/list")
    public ApiResponse<List<AnDataset>> list(@RequestParam(required = false) String dataType) {
        return ApiResponse.success(datasetService.list(dataType));
    }

    @GetMapping("/{id}")
    public ApiResponse<AnDataset> detail(@PathVariable Long id) {
        return ApiResponse.success(datasetService.detail(id));
    }

    @PostMapping
    public ApiResponse<AnDataset> create(@RequestBody DatasetRequest request) {
        RequestContext.requireAdmin();
        return ApiResponse.success(datasetService.create(request), "数据集已创建");
    }

    @PutMapping("/{id}")
    public ApiResponse<?> update(@PathVariable Long id, @RequestBody DatasetRequest request) {
        RequestContext.requireAdmin();
        datasetService.update(id, request);
        return ApiResponse.success("数据集已更新");
    }

    @DeleteMapping("/{id}")
    public ApiResponse<?> delete(@PathVariable Long id) {
        RequestContext.requireAdmin();
        datasetService.delete(id);
        return ApiResponse.success("数据集已删除");
    }

    @GetMapping("/{id}/items")
    public ApiResponse<PageResult<AnDatasetItem>> items(
            @PathVariable Long id,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer pageNum,
            @RequestParam(required = false) Integer pageSize) {
        return ApiResponse.page(datasetService.items(id, keyword, pageNum, pageSize));
    }

    @GetMapping("/{id}/items/all")
    public ApiResponse<List<AnDatasetItem>> allItems(@PathVariable Long id) {
        return ApiResponse.success(datasetService.allItems(id));
    }

    @PostMapping("/{id}/items/text")
    public ApiResponse<Map<String, Object>> addText(@PathVariable Long id,
                                                    @RequestBody TextItemsRequest request) {
        RequestContext.requireAdmin();
        int added = datasetService.addTextItems(id, request.getContents());
        Map<String, Object> result = new LinkedHashMap<String, Object>();
        result.put("added", added);
        return ApiResponse.success(result, "已新增 " + added + " 条文本样本");
    }

    @PostMapping("/{id}/items/upload")
    public ApiResponse<Map<String, Object>> upload(@PathVariable Long id,
                                                   @RequestParam("files") MultipartFile[] files) {
        RequestContext.requireAdmin();
        int added = datasetService.uploadItems(id, files);
        Map<String, Object> result = new LinkedHashMap<String, Object>();
        result.put("added", added);
        return ApiResponse.success(result, "已上传 " + added + " 个样本");
    }

    @DeleteMapping("/item/{itemId}")
    public ApiResponse<?> deleteItem(@PathVariable Long itemId) {
        RequestContext.requireAdmin();
        datasetService.deleteItem(itemId);
        return ApiResponse.success("样本已删除");
    }
}
