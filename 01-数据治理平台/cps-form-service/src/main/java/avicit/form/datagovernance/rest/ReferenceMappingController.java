package avicit.form.datagovernance.rest;

import avicit.form.datagovernance.common.ApiResponse;
import avicit.form.datagovernance.common.PageResult;
import avicit.form.datagovernance.entity.ReferenceMapping;
import avicit.form.datagovernance.service.ReferenceMappingService;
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
 * 参考数据码值映射 Controller
 *
 * @author datagovernance Team
 * @since 2026-08-19
 */
@RestController
@RequestMapping("/api/form")
public class ReferenceMappingController {

    @Autowired
    private ReferenceMappingService mappingService;

    /** 分页查询码值映射列表 */
    @GetMapping("/reference-mapping/list")
    public ApiResponse<List<ReferenceMapping>> getList(@RequestParam Map<String, Object> pageQuery) {
        PageResult<ReferenceMapping> page = mappingService.getList(pageQuery);
        return ApiResponse.page(page.getList(), (int) page.getTotal(), page.getPageNum(), page.getPageSize());
    }

    /** 查询源/目标系统选项 */
    @GetMapping("/reference-mapping/systems")
    public ApiResponse<Map<String, Object>> getSystems() {
        return ApiResponse.success(mappingService.getSystemOptions());
    }

    /** 新增码值映射 */
    @PostMapping("/reference-mapping")
    public ApiResponse<?> add(@RequestBody ReferenceMapping mapping) {
        mappingService.add(mapping);
        return ApiResponse.success("添加成功");
    }

    /** 更新码值映射 */
    @PutMapping("/reference-mapping/{id}")
    public ApiResponse<?> update(@PathVariable Long id, @RequestBody ReferenceMapping mapping) {
        mappingService.update(id, mapping);
        return ApiResponse.success("修改成功");
    }

    /** 删除码值映射 */
    @DeleteMapping("/reference-mapping/{id}")
    public ApiResponse<?> delete(@PathVariable Long id) {
        mappingService.delete(id);
        return ApiResponse.success("删除成功");
    }
}
