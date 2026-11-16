package avicit.form.resultshare.rest;

import avicit.form.resultshare.common.ApiPage;
import avicit.form.resultshare.common.ApiResponse;
import avicit.form.resultshare.common.PageQuery;
import avicit.form.resultshare.common.PageResult;
import avicit.form.resultshare.common.ResultShareException;
import avicit.form.resultshare.dto.RecordImportResult;
import avicit.form.resultshare.dto.ResultQueryRequest;
import avicit.form.resultshare.dto.ResultRecordBatchStatusRequest;
import avicit.form.resultshare.dto.ResultRecordCreateRequest;
import avicit.form.resultshare.dto.ResultRecordResponse;
import avicit.form.resultshare.dto.ResultRecordStatusRequest;
import avicit.form.resultshare.dto.ResultRecordUpdateRequest;
import avicit.form.resultshare.entity.ResultCategory;
import avicit.form.resultshare.entity.ResultFieldDef;
import avicit.form.resultshare.service.IResultCategoryService;
import avicit.form.resultshare.service.IResultFieldDefService;
import avicit.form.resultshare.service.IResultRecordService;
import avicit.form.resultshare.service.ResultImportTemplateBuilder;
import avicit.form.resultshare.service.ResultRecordImportService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.OutputStream;
import java.net.URLEncoder;
import java.util.List;
import java.util.Map;

/**
 * 成果记录接口（对应 §7.1 #20–25、#42）。
 *
 * @author resultshare Team
 * @since 2026-09-23
 */
@RestController
@RequestMapping("/api/form/result-record")
public class ResultRecordController {

    private static final String XLSX_CONTENT_TYPE =
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";

    @Autowired
    private IResultRecordService recordService;

    @Autowired
    private IResultCategoryService categoryService;

    @Autowired
    private IResultFieldDefService fieldDefService;

    @Autowired
    private ResultImportTemplateBuilder templateBuilder;

    @Autowired
    private ResultRecordImportService importService;

    /** #25 回收站列表（DEL_FLAG=1） */
    @GetMapping("/recycle")
    public ApiResponse<PageResult<Map<String, Object>>> recycle(@ModelAttribute PageQuery pageQuery) {
        return ApiPage.of(recordService.recycle(pageQuery));
    }

    /**
     * 状态流转：草稿 → 发布 / 已发布 → 下架 / 回到草稿。
     *
     * <p>「成果维护」列表上的「发布 / 下架」按钮调用；仅管理员。</p>
     *
     * @param id      成果主键
     * @param request 目标状态
     * @return 操作结果
     */
    @PostMapping("/{id}/status")
    public ApiResponse<?> changeStatus(@PathVariable("id") Long id,
                                       @RequestBody ResultRecordStatusRequest request) {
        if (request == null || request.getStatus() == null || request.getStatus().trim().isEmpty()) {
            throw new ResultShareException("状态不能为空");
        }
        return recordService.changeStatus(id, request.getStatus())
                ? ApiResponse.success("状态已更新")
                : ApiResponse.fail("状态更新失败");
    }

    /**
     * 批量状态流转（勾选多条 → 批量发布）。
     *
     * <p>已软删的记录自动跳过，已是目标状态的记录不重复写库；单次上限 500 条。</p>
     *
     * @param request 主键集合 + 目标状态
     * @return 实际变更条数
     */
    @PostMapping("/batch-status")
    public ApiResponse<?> changeStatusBatch(@RequestBody ResultRecordBatchStatusRequest request) {
        if (request == null || request.getStatus() == null || request.getStatus().trim().isEmpty()) {
            throw new ResultShareException("状态不能为空");
        }
        int affected = recordService.changeStatusBatch(request.getIds(), request.getStatus());
        return ApiResponse.success("已处理 " + affected + " 条");
    }

    /** #42 导出 xlsx */
    @PostMapping("/export")
    public void export(@RequestBody ResultQueryRequest request, HttpServletResponse response) {
        response.setContentType(XLSX_CONTENT_TYPE);
        try {
            String fileName = URLEncoder.encode("成果导出.xlsx", "UTF-8");
            response.setHeader("Content-Disposition", "attachment; filename*=UTF-8''" + fileName);
            OutputStream out = response.getOutputStream();
            recordService.export(request, out);
            out.flush();
        } catch (IOException e) {
            throw new avicit.form.resultshare.common.ResultShareException("导出失败: " + e.getMessage());
        }
    }

    /**
     * 模版下载（09 设计 §2，T-R1）：按分类动态生成导入模板（POI XSSF）。
     * 失败（分类不存在 / 不可挂数据 / 无启用字段）走 ResultShareExceptionHandler 返回 JSON。
     */
    @GetMapping("/import-template")
    public void importTemplate(@RequestParam("categoryId") Long categoryId, HttpServletResponse response) {
        ResultCategory category = requireHoldableCategory(categoryId);
        response.setContentType(XLSX_CONTENT_TYPE);
        try {
            String fileName = URLEncoder.encode("成果导入模板-" + category.getCategoryName() + ".xlsx", "UTF-8");
            response.setHeader("Content-Disposition", "attachment; filename*=UTF-8''" + fileName);
            OutputStream out = response.getOutputStream();
            templateBuilder.write(categoryId, out);
            out.flush();
        } catch (IOException e) {
            throw new ResultShareException("模板下载失败: " + e.getMessage());
        }
    }

    /**
     * 批量新增（09 设计 §3，T-R2）：multipart 上传 xlsx，逐行校验 + 逐行独立事务导入。
     * 文件级错误（后缀 / 表头不符 / 重名字段 / 超 500 行）整体拒绝并返回 JSON。
     */
    @PostMapping("/import")
    public ApiResponse<RecordImportResult> importRecords(@RequestParam("file") MultipartFile file,
                                                         @RequestParam("categoryId") Long categoryId) {
        if (file == null || file.isEmpty()) {
            throw new ResultShareException("请选择要导入的文件");
        }
        String name = file.getOriginalFilename();
        if (name == null || !name.toLowerCase().endsWith(".xlsx")) {
            throw new ResultShareException("仅支持 .xlsx 文件，请将 xls 另存为 xlsx 后上传");
        }
        requireHoldableCategory(categoryId);
        List<ResultFieldDef> defs = fieldDefService.listEnabledByCategory(categoryId);
        if (defs.isEmpty()) {
            throw new ResultShareException("该分类无启用字段，无法导入");
        }
        return ApiResponse.success(importService.importRows(categoryId, file, defs));
    }

    /** 分类预检：存在且 CAN_HOLD_DATA=1（模板/导入共用，权限闸由 create() 内既有逻辑兜底） */
    private ResultCategory requireHoldableCategory(Long categoryId) {
        if (categoryId == null) {
            throw new ResultShareException("分类不能为空");
        }
        ResultCategory category = categoryService.getById(categoryId);
        if (category == null) {
            throw new ResultShareException("分类不存在");
        }
        if (!"1".equals(category.getCanHoldData())) {
            throw new ResultShareException("该分类不可挂成果");
        }
        return category;
    }

    /** #20 详情：字段定义 + 各字段值 + 附件分组 */
    @GetMapping("/{id}")
    public ApiResponse<Map<String, Object>> detail(@PathVariable Long id) {
        Map<String, Object> detail = recordService.detail(id);
        if (detail == null) {
            return ApiResponse.fail("记录不存在");
        }
        return ApiResponse.success(detail);
    }

    /** #21 新增（写主表冗余列 + EAV + 重算 SEARCH_TEXT） */
    @PostMapping
    public ApiResponse<ResultRecordResponse> create(@RequestBody ResultRecordCreateRequest request) {
        return ApiResponse.success(recordService.create(request), "创建成功");
    }

    /** #22 编辑 */
    @PutMapping("/{id}")
    public ApiResponse<?> update(@PathVariable Long id, @RequestBody ResultRecordUpdateRequest request) {
        return recordService.update(id, request) ? ApiResponse.success("更新成功") : ApiResponse.fail("更新失败");
    }

    /** #23 软删除（进回收站） */
    @DeleteMapping("/{id}")
    public ApiResponse<?> softDelete(@PathVariable Long id) {
        return recordService.softDelete(id) ? ApiResponse.success("删除成功") : ApiResponse.fail("删除失败");
    }

    /** #24 回收站恢复 */
    @PutMapping("/{id}/restore")
    public ApiResponse<?> restore(@PathVariable Long id) {
        return recordService.restore(id) ? ApiResponse.success("恢复成功") : ApiResponse.fail("恢复失败");
    }
}
