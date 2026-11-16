package avicit.form.datagovernance.rest;

import avicit.form.datagovernance.common.ApiResponse;
import avicit.form.datagovernance.common.PageResult;
import avicit.form.datagovernance.entity.DataElementMapping;
import avicit.form.datagovernance.service.DataElementMappingService;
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
 * 数据元字段映射与合规检查 Controller
 *
 * @author datagovernance Team
 * @since 2026-08-19
 */
@RestController
@RequestMapping("/api/form")
public class DataElementMappingController {

    @Autowired
    private DataElementMappingService mappingService;

    /** 分页查询字段映射列表 */
    @GetMapping("/data-element-mapping/list")
    public ApiResponse<List<DataElementMapping>> getList(@RequestParam Map<String, Object> pageQuery) {
        PageResult<DataElementMapping> page = mappingService.getList(pageQuery);
        return ApiResponse.page(page.getList(), (int) page.getTotal(), page.getPageNum(), page.getPageSize());
    }

    /** 查询物理字段列表（供映射下拉选择） */
    @GetMapping("/data-element-mapping/columns")
    public ApiResponse<List<Map<String, Object>>> getColumns() {
        return ApiResponse.success(mappingService.getColumns());
    }

    /** 批量映射：为指定数据元生成物理字段映射 */
    @PostMapping("/data-element-mapping/batch")
    public ApiResponse<?> batchMap(@RequestBody Map<String, Object> body) {
        String elementCode = body.get("elementCode") == null ? null : body.get("elementCode").toString();
        String elementName = body.get("elementName") == null ? null : body.get("elementName").toString();
        if (elementCode == null || elementCode.trim().isEmpty()) {
            return ApiResponse.fail("缺少数据元编码");
        }
        int created = mappingService.batchMap(elementCode.trim(), elementName);
        return ApiResponse.success(created, "批量映射完成，新增 " + created + " 条映射");
    }

    /** 执行合规检查：回写合规状态并返回统计与明细 */
    @PostMapping("/data-element-mapping/check")
    public ApiResponse<Map<String, Object>> runCheck() {
        return ApiResponse.success(mappingService.runCheck(), "合规检查完成");
    }

    /** 查询合规检查概览（统计 + 明细 + 引用关系图谱） */
    @GetMapping("/data-element-mapping/check/overview")
    public ApiResponse<Map<String, Object>> getOverview() {
        return ApiResponse.success(mappingService.getOverview());
    }
}
