package avicit.form.datagovernance.rest;

import avicit.form.datagovernance.common.ApiResponse;
import avicit.form.datagovernance.common.base.BaseController;
import avicit.form.datagovernance.entity.ConceptEntity;
import avicit.form.datagovernance.entity.ConceptModel;
import avicit.form.datagovernance.entity.ConceptRelation;
import avicit.form.datagovernance.service.IConceptModelService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/form/concept-model")
public class ConceptModelController extends BaseController<IConceptModelService, ConceptModel> {

    @Autowired
    public ConceptModelController(IConceptModelService service) {
        setService(service);
    }

    @GetMapping("/page")
    public ApiResponse<List<ConceptModel>> page(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "20") int pageSize,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String subjectArea,
            @RequestParam(required = false) String status) {
        List<ConceptModel> list = service.findByCondition(keyword, subjectArea, status);
        // 简单分页
        int total = list.size();
        int start = (pageNum - 1) * pageSize;
        int end = Math.min(start + pageSize, total);
        List<ConceptModel> pageList = list.subList(start, end);
        return ApiResponse.page(pageList, total, pageNum, pageSize);
    }

    @GetMapping("/{id}")
    public ApiResponse<ConceptModel> getDetail(@PathVariable Long id) {
        ConceptModel model = service.getDetail(id);
        if (model == null) return ApiResponse.fail("概念模型不存在");
        return ApiResponse.success(model);
    }

    @PostMapping
    public ApiResponse<?> create(@RequestBody ConceptModel model) {
        if (model.getStatus() == null || model.getStatus().isEmpty()) {
            model.setStatus("DRAFT");
        }
        if (model.getCreateBy() == null || model.getCreateBy().isEmpty()) {
            model.setCreateBy("admin");
        }
        return service.save(model) ? ApiResponse.success("创建成功") : ApiResponse.fail("创建失败");
    }

    @PutMapping
    public ApiResponse<?> update(@RequestBody ConceptModel model) {
        if (model.getStatus() == null || model.getStatus().isEmpty()) {
            ConceptModel existing = service.getById(model.getId());
            model.setStatus(existing != null && existing.getStatus() != null && !existing.getStatus().isEmpty()
                    ? existing.getStatus() : "DRAFT");
        }
        if (model.getUpdateBy() == null || model.getUpdateBy().isEmpty()) {
            model.setUpdateBy("admin");
        }
        return service.updateById(model) ? ApiResponse.success("更新成功") : ApiResponse.fail("更新失败");
    }

    @DeleteMapping("/{id}")
    public ApiResponse<?> delete(@PathVariable Long id) {
        return service.removeById(id) ? ApiResponse.success("删除成功") : ApiResponse.fail("删除失败");
    }

    @PostMapping("/{id}/derive-to-logical")
    public ApiResponse<?> deriveToLogical(
            @PathVariable Long id,
            @RequestParam String logicalModelName,
            @RequestParam String layerCode,
            @RequestParam(defaultValue = "admin") String createdBy) {
        try {
            Long logicalModelId = service.deriveToLogical(id, logicalModelName, layerCode, createdBy);
            return ApiResponse.success(logicalModelId, "派生逻辑模型成功");
        } catch (Exception e) {
            return ApiResponse.fail("派生失败: " + e.getMessage());
        }
    }

    // ====== 概念实体管理 ======

    @PostMapping("/entities")
    public ApiResponse<?> createEntity(@RequestBody ConceptEntity entity) {
        service.saveEntity(entity);
        return ApiResponse.success(entity.getId(), "实体创建成功");
    }

    @PutMapping("/entities")
    public ApiResponse<?> updateEntity(@RequestBody ConceptEntity entity) {
        service.updateEntity(entity);
        return ApiResponse.success("实体更新成功");
    }

    @DeleteMapping("/entities/{entityId}")
    public ApiResponse<?> deleteEntity(@PathVariable Long entityId) {
        service.deleteEntity(entityId);
        return ApiResponse.success("实体删除成功");
    }

    // ====== 概念关系管理 ======

    @PostMapping("/relations")
    public ApiResponse<?> createRelation(@RequestBody ConceptRelation relation) {
        service.saveRelation(relation);
        return ApiResponse.success(relation.getId(), "关系创建成功");
    }

    @PutMapping("/relations")
    public ApiResponse<?> updateRelation(@RequestBody ConceptRelation relation) {
        service.updateRelation(relation);
        return ApiResponse.success("关系更新成功");
    }

    @DeleteMapping("/relations/{relationId}")
    public ApiResponse<?> deleteRelation(@PathVariable Long relationId) {
        service.deleteRelation(relationId);
        return ApiResponse.success("关系删除成功");
    }
}
