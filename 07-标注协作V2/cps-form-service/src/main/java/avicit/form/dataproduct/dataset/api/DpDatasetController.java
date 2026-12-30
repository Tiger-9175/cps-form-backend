package avicit.form.dataproduct.dataset.api;

import avicit.form.dataproduct.common.api.DpApiResponse;
import avicit.form.dataproduct.common.api.DpPageResult;
import avicit.form.dataproduct.common.context.DpRequestContext;
import avicit.form.dataproduct.dataset.application.DpDatasetService;
import avicit.form.dataproduct.dataset.domain.DpDataset;
import avicit.form.dataproduct.dataset.domain.DpDatasetVersion;
import avicit.form.dataproduct.dataset.dto.DpDatasetRequest;
import avicit.form.dataproduct.dataset.dto.DpDatasetVersionRequest;
import avicit.form.dataproduct.dataset.dto.DpOssItemRequest;
import avicit.form.dataproduct.dataset.dto.DpTextItemRequest;
import avicit.form.dataproduct.dataset.dto.DpVersionItemView;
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

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 数据集 / 版本 / 样本接口。 */
@RestController
@RequestMapping("/api/form/dp/datasets")
public class DpDatasetController {

    @Autowired
    private DpDatasetService datasetService;

    @GetMapping
    public DpApiResponse<DpPageResult<DpDataset>> page(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String dataType,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Integer pageNum,
            @RequestParam(required = false) Integer pageSize) {
        return DpApiResponse.success(datasetService.page(keyword, dataType, status, pageNum, pageSize));
    }

    @GetMapping("/{id}")
    public DpApiResponse<DpDataset> detail(@PathVariable Long id) {
        return DpApiResponse.success(datasetService.detail(id));
    }

    @PostMapping
    public DpApiResponse<DpDataset> create(@RequestBody DpDatasetRequest request) {
        DpRequestContext.requireAdmin();
        return DpApiResponse.success(datasetService.create(request), "数据集已创建");
    }

    @PutMapping("/{id}")
    public DpApiResponse<?> update(@PathVariable Long id, @RequestBody DpDatasetRequest request) {
        DpRequestContext.requireAdmin();
        datasetService.update(id, request);
        return DpApiResponse.success(null, "数据集已更新");
    }

    @DeleteMapping("/{id}")
    public DpApiResponse<?> disable(@PathVariable Long id) {
        DpRequestContext.requireAdmin();
        datasetService.disable(id);
        return DpApiResponse.success(null, "数据集已停用");
    }

    @GetMapping("/{id}/versions")
    public DpApiResponse<List<DpDatasetVersion>> versions(@PathVariable Long id) {
        return DpApiResponse.success(datasetService.versions(id));
    }

    @PostMapping("/{id}/versions")
    public DpApiResponse<DpDatasetVersion> createVersion(
            @PathVariable Long id,
            @RequestBody(required = false) DpDatasetVersionRequest request) {
        DpRequestContext.requireAdmin();
        return DpApiResponse.success(datasetService.createVersion(id, request), "版本已创建");
    }

    @PostMapping("/{id}/versions/{versionId}/freeze")
    public DpApiResponse<DpDatasetVersion> freezeVersion(@PathVariable Long id,
                                                         @PathVariable Long versionId) {
        DpRequestContext.requireAdmin();
        return DpApiResponse.success(datasetService.freezeVersion(id, versionId), "版本已冻结");
    }

    @GetMapping("/{id}/versions/{versionId}/items")
    public DpApiResponse<DpPageResult<DpVersionItemView>> versionItems(
            @PathVariable Long id,
            @PathVariable Long versionId,
            @RequestParam(required = false) Integer pageNum,
            @RequestParam(required = false) Integer pageSize) {
        return DpApiResponse.success(datasetService.versionItems(id, versionId, pageNum, pageSize));
    }

    @GetMapping("/{id}/items")
    public DpApiResponse<DpPageResult<DpVersionItemView>> items(
            @PathVariable Long id,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer pageNum,
            @RequestParam(required = false) Integer pageSize) {
        return DpApiResponse.success(datasetService.items(id, keyword, pageNum, pageSize));
    }

    @PostMapping("/{id}/items/oss")
    public DpApiResponse<Map<String, Object>> addOssItem(@PathVariable Long id,
                                                         @RequestBody DpOssItemRequest request) {
        DpRequestContext.requireAdmin();
        int added = datasetService.addOssItem(id, request);
        Map<String, Object> result = new LinkedHashMap<String, Object>();
        result.put("added", added);
        return DpApiResponse.success(result, "已新增 " + added + " 个样本");
    }

    @PostMapping("/{id}/items/text")
    public DpApiResponse<Map<String, Object>> addText(@PathVariable Long id,
                                                      @RequestBody DpTextItemRequest request) {
        DpRequestContext.requireAdmin();
        int added = datasetService.addTextItems(id, request == null ? null : request.getContents());
        Map<String, Object> result = new LinkedHashMap<String, Object>();
        result.put("added", added);
        return DpApiResponse.success(result, "已新增 " + added + " 条文本样本");
    }

    @DeleteMapping("/items/{itemId}")
    public DpApiResponse<?> deleteItem(@PathVariable Long itemId) {
        DpRequestContext.requireAdmin();
        datasetService.deleteItem(itemId);
        return DpApiResponse.success(null, "样本已删除");
    }
}
