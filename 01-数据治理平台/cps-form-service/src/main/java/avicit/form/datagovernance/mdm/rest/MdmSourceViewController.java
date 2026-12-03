package avicit.form.datagovernance.mdm.rest;

import avicit.form.datagovernance.common.ApiResponse;
import avicit.form.datagovernance.mdm.entity.MdmFieldMapping;
import avicit.form.datagovernance.mdm.entity.MdmMappingVersion;
import avicit.form.datagovernance.mdm.entity.MdmSourceView;
import avicit.form.datagovernance.mdm.entity.MdmSyncLog;
import avicit.form.datagovernance.mdm.service.MdmSourceViewService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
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
 * MDM 源视图管理 Controller
 *
 * <p>路由前缀：/api/form/mdm/source-views
 * 覆盖：源视图 CRUD、字段映射、数据预览、全量抽取、同步日志</p>
 *
 * @since 2026-08-07
 */
@RestController
@RequestMapping("/api/form/mdm/source-views")
public class MdmSourceViewController {

    private static final Logger log = LoggerFactory.getLogger(MdmSourceViewController.class);

    @Autowired
    private MdmSourceViewService sourceViewService;

    // ==================== 源视图 CRUD ====================

    @GetMapping
    public ApiResponse<?> listSourceViews(@RequestParam(required = false) Long domainId) {
        try {
            List<MdmSourceView> list;
            if (domainId != null) {
                list = sourceViewService.listSourceViewsByDomain(domainId);
            } else {
                list = sourceViewService.listAllSourceViews();
            }
            return ApiResponse.success(list);
        } catch (Exception e) {
            log.error("查询源视图列表失败", e);
            return ApiResponse.fail(e.getMessage());
        }
    }

    @GetMapping("/{id}")
    public ApiResponse<?> getSourceView(@PathVariable Long id) {
        try {
            MdmSourceView view = sourceViewService.getSourceView(id);
            if (view == null) {
                return ApiResponse.fail("源视图不存在");
            }
            return ApiResponse.success(view);
        } catch (Exception e) {
            log.error("查询源视图详情失败", e);
            return ApiResponse.fail(e.getMessage());
        }
    }

    @PostMapping
    public ApiResponse<?> createSourceView(@RequestBody MdmSourceView view) {
        try {
            MdmSourceView created = sourceViewService.createSourceView(view);
            return ApiResponse.success(created, "创建成功");
        } catch (Exception e) {
            log.error("创建源视图失败", e);
            return ApiResponse.fail(e.getMessage());
        }
    }

    @PutMapping("/{id}")
    public ApiResponse<?> updateSourceView(@PathVariable Long id, @RequestBody MdmSourceView view) {
        try {
            view.setId(id);
            MdmSourceView updated = sourceViewService.updateSourceView(view);
            return ApiResponse.success(updated, "更新成功");
        } catch (Exception e) {
            log.error("更新源视图失败", e);
            return ApiResponse.fail(e.getMessage());
        }
    }

    @DeleteMapping("/{id}")
    public ApiResponse<?> deleteSourceView(@PathVariable Long id) {
        try {
            sourceViewService.deleteSourceView(id);
            return ApiResponse.success(null, "删除成功");
        } catch (Exception e) {
            log.error("删除源视图失败", e);
            return ApiResponse.fail(e.getMessage());
        }
    }

    // ==================== 字段映射 ====================

    @GetMapping("/{sourceViewId}/field-mappings")
    public ApiResponse<?> getFieldMappings(@PathVariable Long sourceViewId) {
        try {
            List<MdmFieldMapping> mappings = sourceViewService.getMappingsByViewId(sourceViewId);
            return ApiResponse.success(mappings);
        } catch (Exception e) {
            log.error("查询字段映射失败", e);
            return ApiResponse.fail(e.getMessage());
        }
    }

    @PostMapping("/{sourceViewId}/field-mappings")
    public ApiResponse<?> saveFieldMappings(@PathVariable Long sourceViewId,
                                            @RequestBody List<MdmFieldMapping> mappings) {
        try {
            sourceViewService.saveMappings(sourceViewId, mappings);
            return ApiResponse.success(null, "保存成功");
        } catch (Exception e) {
            log.error("保存字段映射失败", e);
            return ApiResponse.fail(e.getMessage());
        }
    }

    // ==================== 数据预览 ====================

    @PostMapping("/preview")
    public ApiResponse<?> previewSourceView(@RequestBody Map<String, Object> body) {
        try {
            String sql = body == null ? null : String.valueOf(body.get("sql"));
            int limit = 10;
            if (body != null && body.get("limit") != null) {
                try {
                    limit = Integer.parseInt(String.valueOf(body.get("limit")).trim());
                } catch (NumberFormatException ignore) {
                    limit = 10;
                }
            }
            Map<String, Object> result = sourceViewService.previewSourceView(sql, limit);
            return ApiResponse.success(result);
        } catch (Exception e) {
            log.error("预览数据失败", e);
            return ApiResponse.fail(e.getMessage());
        }
    }

    // ==================== 全量抽取 ====================

    @PostMapping("/{sourceViewId}/execute")
    public ApiResponse<?> executeLoad(@PathVariable Long sourceViewId,
                                      @RequestParam(required = false) String operator) {
        try {
            Map<String, Object> result = sourceViewService.executeLoad(sourceViewId, operator);
            return ApiResponse.success(result, "抽取完成");
        } catch (Exception e) {
            log.error("执行抽取失败", e);
            return ApiResponse.fail(e.getMessage());
        }
    }

    // ==================== 同步日志 ====================

    @GetMapping("/{sourceViewId}/sync-logs")
    public ApiResponse<?> getSyncLogs(@PathVariable Long sourceViewId) {
        try {
            List<MdmSyncLog> logs = sourceViewService.getSyncLogsByViewId(sourceViewId);
            return ApiResponse.success(logs);
        } catch (Exception e) {
            log.error("查询同步日志失败", e);
            return ApiResponse.fail(e.getMessage());
        }
    }

    /**
     * 字段映射版本列表（2026-12-03）。
     *
     * <p>每次映射内容实际变更都会升版留档，本端点返回历史版本，
     * 用于回答「上一版映射包含哪些字段」「什么时候改的、谁改的」。</p>
     *
     * <p>列表不返回 mappingsJson（CLOB），完整配置请调详情端点。</p>
     */
    @GetMapping("/{sourceViewId}/mapping-versions")
    public ApiResponse<?> listMappingVersions(@PathVariable Long sourceViewId) {
        try {
            return ApiResponse.success(sourceViewService.listMappingVersions(sourceViewId));
        } catch (Exception e) {
            log.error("查询字段映射版本列表失败, sourceViewId={}", sourceViewId, e);
            return ApiResponse.fail("查询失败：" + e.getMessage());
        }
    }

    /**
     * 指定版次的完整映射配置（含 mappingsJson）。
     *
     * <p>用于「对比某一版映射与当前映射的差异」。</p>
     */
    @GetMapping("/{sourceViewId}/mapping-versions/{versionNo}")
    public ApiResponse<?> getMappingVersion(@PathVariable Long sourceViewId,
                                            @PathVariable Integer versionNo) {
        try {
            MdmMappingVersion ver = sourceViewService.getMappingVersion(sourceViewId, versionNo);
            if (ver == null) {
                return ApiResponse.fail("版本不存在：V" + versionNo);
            }
            return ApiResponse.success(ver);
        } catch (Exception e) {
            log.error("查询字段映射版本失败, sourceViewId={}, versionNo={}", sourceViewId, versionNo, e);
            return ApiResponse.fail("查询失败：" + e.getMessage());
        }
    }
}
