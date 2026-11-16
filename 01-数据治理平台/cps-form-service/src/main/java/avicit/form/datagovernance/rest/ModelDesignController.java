package avicit.form.datagovernance.rest;

import avicit.form.datagovernance.common.ApiResponse;
import avicit.form.datagovernance.entity.ModelDesign;
import avicit.form.datagovernance.entity.ModelField;
import avicit.form.datagovernance.entity.ModelTable;
import avicit.form.datagovernance.entity.ModelTableTag;
import avicit.form.datagovernance.entity.ModelVersion;
import avicit.form.datagovernance.service.ModelDesignService;
import avicit.form.datagovernance.service.ModelDesignService.PublishResult;
import avicit.form.datagovernance.service.ModelDesignService.ValidationIssue;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 数据建模平台控制器
 *
 * @author datagovernance Team
 * @since 2026-08-02
 */
@RestController
@RequestMapping("/api/form/model")
public class ModelDesignController {

    @Autowired
    private ModelDesignService modelDesignService;

    // ====== 模型 CRUD ======

    @GetMapping("/list")
    public ApiResponse<List<ModelDesign>> list(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String layerCode,
            @RequestParam(required = false) String status) {
        return ApiResponse.success(modelDesignService.findAll(keyword, layerCode, status));
    }

    @GetMapping("/{id}")
    public ApiResponse<ModelDesign> getById(@PathVariable Long id) {
        return ApiResponse.success(modelDesignService.findById(id));
    }

    @PostMapping
    public ApiResponse<ModelDesign> create(@RequestBody ModelDesign model,
                                            @RequestParam(defaultValue = "admin") String createdBy) {
        return ApiResponse.success(modelDesignService.create(model, createdBy));
    }

    @PutMapping("/{id}")
    public ApiResponse<?> update(@PathVariable Long id, @RequestBody ModelDesign model) {
        model.setId(id);
        modelDesignService.update(model);
        return ApiResponse.success("更新成功");
    }

    @DeleteMapping("/{id}")
    public ApiResponse<?> delete(@PathVariable Long id) {
        modelDesignService.delete(id);
        return ApiResponse.success("删除成功");
    }

    // ====== 表/字段管理 ======

    @GetMapping("/{modelId}/tables")
    public ApiResponse<List<ModelTable>> getTables(@PathVariable Long modelId) {
        return ApiResponse.success(modelDesignService.getTablesWithFields(modelId));
    }

    @PostMapping("/{modelId}/tables")
    public ApiResponse<ModelTable> addTable(@PathVariable Long modelId, @RequestBody ModelTable table) {
        table.setModelId(modelId);
        return ApiResponse.success(modelDesignService.addTable(table));
    }

    @PutMapping("/tables/{tableId}")
    public ApiResponse<?> updateTable(@PathVariable Long tableId, @RequestBody ModelTable table) {
        table.setId(tableId);
        modelDesignService.updateTable(table);
        return ApiResponse.success("更新成功");
    }

    @DeleteMapping("/tables/{tableId}")
    public ApiResponse<?> deleteTable(@PathVariable Long tableId) {
        modelDesignService.deleteTable(tableId);
        return ApiResponse.success("删除成功");
    }

    @PostMapping("/tables/{tableId}/fields")
    public ApiResponse<?> addField(@PathVariable Long tableId, @RequestBody ModelField field) {
        field.setTableId(tableId);
        return ApiResponse.success(modelDesignService.addField(field));
    }

    @PutMapping("/fields/{fieldId}")
    public ApiResponse<?> updateField(@PathVariable Long fieldId, @RequestBody ModelField field) {
        field.setId(fieldId);
        modelDesignService.updateField(field);
        return ApiResponse.success("更新成功");
    }

    @DeleteMapping("/fields/{fieldId}")
    public ApiResponse<?> deleteField(@PathVariable Long fieldId) {
        modelDesignService.deleteField(fieldId);
        return ApiResponse.success("删除成功");
    }

    @PutMapping("/tables/{tableId}/fields")
    public ApiResponse<?> saveFields(@PathVariable Long tableId, @RequestBody List<ModelField> fields) {
        modelDesignService.saveFields(tableId, fields);
        return ApiResponse.success("保存成功");
    }

    @GetMapping("/tables/{tableId}/tags")
    public ApiResponse<List<ModelTableTag>> getTags(@PathVariable Long tableId) {
        return ApiResponse.success(modelDesignService.getTags(tableId));
    }

    @PutMapping("/tables/{tableId}/tags")
    public ApiResponse<?> saveTags(@PathVariable Long tableId, @RequestBody List<ModelTableTag> tags) {
        modelDesignService.saveTags(tableId, tags);
        return ApiResponse.success("保存成功");
    }

    // ====== 校验 ======

    @GetMapping("/{modelId}/validate")
    public ApiResponse<List<ValidationIssue>> validate(@PathVariable Long modelId) {
        return ApiResponse.success(modelDesignService.validateModel(modelId));
    }

    @GetMapping("/{modelId}/validate-flow")
    public ApiResponse<List<ValidationIssue>> validateFlow(@PathVariable Long modelId) {
        return ApiResponse.success(modelDesignService.validateFlow(modelId));
    }

    // ====== DDL 生成 ======

    @GetMapping("/{modelId}/ddl")
    public ApiResponse<Map<String, String>> generateDDL(@PathVariable Long modelId) {
        return ApiResponse.success(java.util.Collections.singletonMap("ddl", modelDesignService.generateDDL(modelId)));
    }

    // ====== 发布 ======

    @PostMapping("/{modelId}/publish")
    public ApiResponse<PublishResult> publish(@PathVariable Long modelId,
                                               @RequestBody Map<String, String> body) {
        String changeDesc = body.getOrDefault("changeDesc", "");
        String createdBy = body.getOrDefault("createdBy", "admin");
        return ApiResponse.success(modelDesignService.publish(modelId, changeDesc, createdBy));
    }

    // ====== 版本管理 ======

    @GetMapping("/{modelId}/versions")
    public ApiResponse<List<ModelVersion>> getVersions(@PathVariable Long modelId) {
        return ApiResponse.success(modelDesignService.getVersions(modelId));
    }

    @GetMapping("/versions/{versionId}")
    public ApiResponse<ModelVersion> getVersion(@PathVariable Long versionId) {
        return ApiResponse.success(modelDesignService.getVersion(versionId));
    }

    @GetMapping("/versions/{versionId}/ddl")
    public ApiResponse<Map<String, String>> getVersionDDL(@PathVariable Long versionId) {
        return ApiResponse.success(java.util.Collections.singletonMap("ddl", modelDesignService.getVersionDDL(versionId)));
    }
}
