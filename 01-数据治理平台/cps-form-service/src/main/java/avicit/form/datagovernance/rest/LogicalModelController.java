package avicit.form.datagovernance.rest;

import avicit.form.datagovernance.common.ApiResponse;
import avicit.form.datagovernance.common.base.BaseController;
import avicit.form.datagovernance.entity.LogicalModel;
import avicit.form.datagovernance.entity.LogicalTable;
import avicit.form.datagovernance.entity.LogicalField;
import avicit.form.datagovernance.entity.LogicalTag;
import avicit.form.datagovernance.service.ILogicalModelService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/form/logical-model")
public class LogicalModelController extends BaseController<ILogicalModelService, LogicalModel> {

    @Autowired
    public LogicalModelController(ILogicalModelService service) {
        setService(service);
    }

    @GetMapping("/page")
    public ApiResponse<List<LogicalModel>> page(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "20") int pageSize,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String layerCode,
            @RequestParam(required = false) Long conceptModelId,
            @RequestParam(required = false) String status) {
        List<LogicalModel> list = service.findByCondition(keyword, layerCode, conceptModelId, status);
        int total = list.size();
        int start = (pageNum - 1) * pageSize;
        int end = Math.min(start + pageSize, total);
        List<LogicalModel> pageList = list.subList(start, end);
        return ApiResponse.page(pageList, total, pageNum, pageSize);
    }

    @GetMapping("/{id}")
    public ApiResponse<LogicalModel> getDetail(@PathVariable Long id) {
        LogicalModel model = service.getDetail(id);
        if (model == null) return ApiResponse.fail("逻辑模型不存在");
        return ApiResponse.success(model);
    }

    @PostMapping
    public ApiResponse<?> create(@RequestBody LogicalModel model) {
        if (model.getStatus() == null || model.getStatus().isEmpty()) {
            model.setStatus("DRAFT");
        }
        if (model.getNormalizationLevel() == null || model.getNormalizationLevel().isEmpty()) {
            model.setNormalizationLevel("3NF");
        }
        if (model.getCreateBy() == null || model.getCreateBy().isEmpty()) {
            model.setCreateBy("admin");
        }
        return service.save(model) ? ApiResponse.success("创建成功") : ApiResponse.fail("创建失败");
    }

    @PutMapping
    public ApiResponse<?> update(@RequestBody LogicalModel model) {
        return service.updateById(model) ? ApiResponse.success("更新成功") : ApiResponse.fail("更新失败");
    }

    @DeleteMapping("/{id}")
    public ApiResponse<?> delete(@PathVariable Long id) {
        return service.removeById(id) ? ApiResponse.success("删除成功") : ApiResponse.fail("删除失败");
    }

    @PostMapping("/{id}/derive-to-physical")
    public ApiResponse<?> deriveToPhysical(
            @PathVariable Long id,
            @RequestParam String physicalModelName,
            @RequestParam(defaultValue = "admin") String createdBy) {
        try {
            Long physicalModelId = service.deriveToPhysical(id, physicalModelName, createdBy);
            return ApiResponse.success(physicalModelId, "派生物理模型成功");
        } catch (Exception e) {
            return ApiResponse.fail("派生失败: " + e.getMessage());
        }
    }

    // ====== 逻辑表管理 ======

    @PostMapping("/tables")
    public ApiResponse<LogicalTable> createTable(@RequestBody LogicalTable table) {
        LogicalTable created = service.createTable(table);
        return ApiResponse.success(created, "逻辑表创建成功");
    }

    @PutMapping("/tables")
    public ApiResponse<?> updateTable(@RequestBody LogicalTable table) {
        service.updateTable(table);
        return ApiResponse.success("逻辑表更新成功");
    }

    @DeleteMapping("/tables/{tableId}")
    public ApiResponse<?> deleteTable(@PathVariable Long tableId) {
        service.deleteTable(tableId);
        return ApiResponse.success("逻辑表删除成功");
    }

    // ====== 逻辑字段管理 ======

    @PutMapping("/tables/{tableId}/fields")
    public ApiResponse<?> saveFields(@PathVariable Long tableId, @RequestBody List<LogicalField> fields) {
        service.saveFields(tableId, fields);
        return ApiResponse.success("字段保存成功");
    }

    // ====== 逻辑标签管理 ======

    @PutMapping("/tables/{tableId}/tags")
    public ApiResponse<?> saveTags(@PathVariable Long tableId, @RequestBody List<LogicalTag> tags) {
        service.saveTags(tableId, tags);
        return ApiResponse.success("标签保存成功");
    }
}
