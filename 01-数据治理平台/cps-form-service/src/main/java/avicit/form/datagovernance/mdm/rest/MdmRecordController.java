package avicit.form.datagovernance.mdm.rest;

import avicit.form.datagovernance.mdm.util.MdmUserContext;
import avicit.form.datagovernance.common.ApiResponse;
import avicit.form.datagovernance.mdm.entity.MdmMergeLog;
import avicit.form.datagovernance.mdm.entity.MdmRecord;
import avicit.form.datagovernance.mdm.entity.MdmRecordVersion;
import avicit.form.datagovernance.mdm.service.MdmRecordService;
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

import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import java.util.Map;

/**
 * MDM 主数据记录管理 Controller
 *
 * <p>路由前缀：/api/form/mdm/records
 * 覆盖：记录 CRUD、状态变更、批量导入导出、黄金记录标记、
 * 重复识别、合并、版本历史、回滚与分发</p>
 *
 * @since 2026-08-07
 */
@RestController
@RequestMapping("/api/form/mdm/records")
public class MdmRecordController {

    private static final Logger log = LoggerFactory.getLogger(MdmRecordController.class);

    @Autowired
    private MdmRecordService recordService;

    // ==================== 记录 CRUD ====================

    @GetMapping
    public ApiResponse<?> listRecords(@RequestParam(required = false) Long domainId,
                                       @RequestParam(required = false) String keyword,
                                       @RequestParam(required = false) String status,
                           @RequestParam(required = false) Integer mappingVersion) {
        try {
            List<MdmRecord> list = recordService.listRecords(domainId, keyword, status, mappingVersion);
            // 2026-11-23：改用 page 包装，补上 total —— 原先只返回数组，
            // 前端分页组件拿不到总数（total 恒为 undefined）。
            int size = list == null ? 0 : list.size();
            return ApiResponse.page(list, size, 1, size);
        } catch (Exception e) {
            log.error("查询记录列表失败", e);
            return ApiResponse.fail(e.getMessage());
        }
    }

    @GetMapping("/{id}")
    public ApiResponse<?> getRecord(@PathVariable Long id) {
        try {
            MdmRecord record = recordService.getRecordById(id);
            if (record == null) {
                return ApiResponse.fail("记录不存在");
            }
            return ApiResponse.success(record);
        } catch (Exception e) {
            log.error("查询记录详情失败", e);
            return ApiResponse.fail(e.getMessage());
        }
    }

    @PostMapping
    public ApiResponse<?> createRecord(@RequestBody MdmRecord record) {
        try {
            MdmRecord created = recordService.createRecord(record);
            return ApiResponse.success(created, "创建成功");
        } catch (Exception e) {
            log.error("创建记录失败", e);
            return ApiResponse.fail(e.getMessage());
        }
    }

    @PutMapping("/{id}")
    public ApiResponse<?> updateRecord(@PathVariable Long id, @RequestBody MdmRecord record) {
        try {
            record.setId(id);
            MdmRecord updated = recordService.updateRecord(record);
            return ApiResponse.success(updated, "更新成功");
        } catch (Exception e) {
            log.error("更新记录失败", e);
            return ApiResponse.fail(e.getMessage());
        }
    }

    @DeleteMapping("/{id}")
    public ApiResponse<?> deleteRecord(@PathVariable Long id) {
        try {
            recordService.deleteRecord(id);
            return ApiResponse.success(null, "删除成功");
        } catch (Exception e) {
            log.error("删除记录失败", e);
            return ApiResponse.fail(e.getMessage());
        }
    }

    @PutMapping("/{id}/status")
    public ApiResponse<?> changeStatus(@PathVariable Long id, @RequestParam String status) {
        try {
            recordService.changeStatus(id, status);
            return ApiResponse.success(null, "状态更新成功");
        } catch (Exception e) {
            log.error("更新记录状态失败", e);
            return ApiResponse.fail(e.getMessage());
        }
    }

    // ==================== 批量导入 / 导出 ====================

    @PostMapping("/batch-import")
    public ApiResponse<?> batchImport(@RequestBody Map<String, Object> params) {
        try {
            Long domainId = toLong(params.get("domainId"));
            // 2026-12-01：操作人不再兜底 admin（审计失真），改由后端从登录上下文取
            String operator = MdmUserContext.currentUserOrDefault(
                    params.get("operator") == null ? null : params.get("operator").toString());
            @SuppressWarnings("unchecked")
            List<Map<String, Object>> rows = (List<Map<String, Object>>) params.get("rows");
            Map<String, Object> result = recordService.batchImport(domainId, rows, operator);
            return ApiResponse.success(result);
        } catch (Exception e) {
            log.error("批量导入失败", e);
            return ApiResponse.fail(e.getMessage());
        }
    }

    @GetMapping("/export")
    public ApiResponse<?> exportRecords(@RequestParam Long domainId,
                                         @RequestParam(required = false) String keyword,
                                         @RequestParam(required = false) String status,
                                         @RequestParam(required = false) String format) {
        try {
            Map<String, Object> result = recordService.exportRecords(domainId, keyword, status, format);
            return ApiResponse.success(result);
        } catch (Exception e) {
            log.error("导出记录失败", e);
            return ApiResponse.fail(e.getMessage());
        }
    }

    /**
     * 下载 CSV 文件（2026-11-23 新增）。
     *
     * <p>与 {@code /export} 的区别：那个只返回 JSON 里的字符串内容，浏览器不会触发下载；
     * 本接口直接写二进制流并带 {@code Content-Disposition}，点击即下载。</p>
     *
     * <p>列 = 系统字段 + 该域 {@code IS_VISIBLE=1} 的业务字段（从 ATTRIBUTES_JSON 展开），
     * 隐藏字段不导出；文件带 UTF-8 BOM，Excel 双击打开中文不乱码。</p>
     *
     * <p>GET /api/form/mdm/records/export-file?domainId=1&amp;keyword=&amp;status=&amp;tagId=</p>
     */
    @GetMapping("/export-file")
    public void exportFile(@RequestParam Long domainId,
                           @RequestParam(required = false) String keyword,
                           @RequestParam(required = false) String status,
                           @RequestParam(required = false) Long tagId,
                           HttpServletResponse response) throws IOException {
        byte[] bytes = recordService.exportCsv(domainId, keyword, status, tagId);
        String fileName = "mdm_export_" + System.currentTimeMillis() + ".csv";
        response.reset();
        response.setContentType("text/csv; charset=UTF-8");
        response.setCharacterEncoding("UTF-8");
        response.setHeader("Content-Disposition", "attachment; filename=\"" + fileName + "\"");
        response.setHeader("Content-Length", String.valueOf(bytes.length));
        response.getOutputStream().write(bytes);
        response.getOutputStream().flush();
    }

    // ==================== 重复识别 & 合并 ====================

    @PostMapping("/{recordId}/find-duplicates")
    public ApiResponse<?> findDuplicates(@PathVariable Long recordId) {
        try {
            Map<String, Object> result = recordService.findDuplicates(recordId);
            return ApiResponse.success(result);
        } catch (Exception e) {
            log.error("重复识别失败", e);
            return ApiResponse.fail(e.getMessage());
        }
    }

    @PostMapping("/merge")
    public ApiResponse<?> mergeRecords(@RequestBody Map<String, Object> params) {
        try {
            recordService.mergeRecords(params);
            return ApiResponse.success(null, "合并成功");
        } catch (Exception e) {
            log.error("合并记录失败", e);
            return ApiResponse.fail(e.getMessage());
        }
    }

    @GetMapping("/{recordId}/merge-history")
    public ApiResponse<?> getMergeHistory(@PathVariable Long recordId) {
        try {
            List<MdmMergeLog> logs = recordService.getMergeHistory(recordId);
            return ApiResponse.success(logs);
        } catch (Exception e) {
            log.error("查询合并历史失败", e);
            return ApiResponse.fail(e.getMessage());
        }
    }

    // ==================== 版本历史 & 回滚 ====================

    @GetMapping("/{recordId}/versions")
    public ApiResponse<?> getVersions(@PathVariable Long recordId) {
        try {
            List<MdmRecordVersion> versions = recordService.getVersionHistory(recordId);
            return ApiResponse.success(versions);
        } catch (Exception e) {
            log.error("查询版本历史失败", e);
            return ApiResponse.fail(e.getMessage());
        }
    }

    @PostMapping("/{recordId}/rollback")
    public ApiResponse<?> rollbackToVersion(@PathVariable Long recordId, @RequestParam Integer targetVersion) {
        try {
            recordService.rollbackToVersion(recordId, targetVersion);
            return ApiResponse.success(null, "回滚成功");
        } catch (Exception e) {
            log.error("回滚失败", e);
            return ApiResponse.fail(e.getMessage());
        }
    }

    // ==================== 分发 ====================

    @PostMapping("/{recordId}/distribute")
    public ApiResponse<?> distribute(@PathVariable Long recordId,
                                     @RequestParam(required = false, defaultValue = "UPDATE") String action) {
        try {
            recordService.distribute(recordId, action);
            return ApiResponse.success(null, "分发成功");
        } catch (Exception e) {
            log.error("分发失败", e);
            return ApiResponse.fail(e.getMessage());
        }
    }

    private Long toLong(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof Number) {
            return ((Number) value).longValue();
        }
        try {
            return Long.valueOf(value.toString().trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
