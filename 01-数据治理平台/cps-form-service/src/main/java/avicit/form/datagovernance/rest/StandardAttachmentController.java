package avicit.form.datagovernance.rest;

import avicit.form.datagovernance.common.ApiResponse;
import avicit.form.datagovernance.common.PageResult;
import avicit.form.datagovernance.dto.StandardAttachmentConfirmRequest;
import avicit.form.datagovernance.dto.StandardAttachmentItemRequest;
import avicit.form.datagovernance.dto.StandardAttachmentParseResultRequest;
import avicit.form.datagovernance.service.StandardAttachmentService;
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
import org.springframework.web.multipart.MultipartFile;

import javax.validation.Valid;
import java.io.IOException;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 标准文档附件控制器
 *
 * <p><b>迁移说明（P3-4）</b>：updateParseResult/confirmParsedItems/updateItemId 入参由 Map
 * 替换为强类型 DTO，添加 @Valid 校验。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-22
 */
@RestController
@RequestMapping("/api/form")
public class StandardAttachmentController {

    private static final Logger log = LoggerFactory.getLogger(StandardAttachmentController.class);

    @Autowired
    private StandardAttachmentService attachmentService;

    /**
     * 分页查询附件（不含BLOB）
     */
    @GetMapping("/standard-attachment/list")
    public ApiResponse<PageResult<Map<String, Object>>> getAttachmentList(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String parseStatus,
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "20") int pageSize) {
        log.debug("GET /api/form/standard-attachment/list");
        Map<String, Object> query = new HashMap<>();
        query.put("keyword", keyword);
        query.put("parseStatus", parseStatus);
        query.put("pageNum", pageNum);
        query.put("pageSize", pageSize);
        PageResult<Map<String, Object>> result = attachmentService.getAttachmentPage(query);
        return ApiResponse.success(result);
    }

    /**
     * 查询附件详情（含解析结果）
     */
    @GetMapping("/standard-attachment/{id}")
    public ApiResponse<Map<String, Object>> getAttachmentDetail(@PathVariable Long id) {
        log.debug("GET /api/form/standard-attachment/{}", id);
        Map<String, Object> attachment = attachmentService.getAttachmentDetail(id);
        return ApiResponse.success(attachment);
    }

    /**
     * 上传PDF/Word文档
     */
    @PostMapping("/standard-attachment/upload")
    public ApiResponse<String> uploadAttachment(@RequestParam("file") MultipartFile file) {
        log.info("POST /api/form/standard-attachment/upload, fileName={}", file.getOriginalFilename());

        String fileName = file.getOriginalFilename();
        String fileType = getFileType(fileName);
        if (fileType == null) {
            return ApiResponse.error("不支持的文件类型，仅支持 PDF 和 DOCX 格式");
        }

        Map<String, Object> attachData = new HashMap<>();
        attachData.put("fileName", fileName);
        attachData.put("fileType", fileType);
        attachData.put("fileSize", file.getSize());
        try {
            attachData.put("fileBlob", file.getBytes());
        } catch (IOException e) {
            log.error("读取上传文件失败", e);
            return ApiResponse.error("读取上传文件失败: " + e.getMessage());
        }
        attachData.put("parseStatus", "PENDING");
        attachData.put("uploadTime", new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new java.util.Date()));

        attachmentService.uploadAttachment(attachData);
        return ApiResponse.success("文档上传成功");
    }

    /**
     * 获取文件BLOB（下载用）
     */
    @GetMapping("/standard-attachment/{id}/download")
    public ApiResponse<Map<String, Object>> downloadAttachment(@PathVariable Long id) {
        log.debug("GET /api/form/standard-attachment/{}/download", id);
        Map<String, Object> blobData = attachmentService.getAttachmentBlob(id);
        return ApiResponse.success(blobData);
    }

    /**
     * 更新AI解析结果
     * <p>P3-4：入参由 Map 替换为 {@link StandardAttachmentParseResultRequest}，添加 @Valid 校验</p>
     */
    @PutMapping("/standard-attachment/{id}/parse-result")
    public ApiResponse<String> updateParseResult(@PathVariable Long id,
                                                  @RequestBody @Valid StandardAttachmentParseResultRequest request) {
        log.info("PUT /api/form/standard-attachment/{}/parse-result -> {}", id, request.getParseStatus());
        attachmentService.updateParseResult(id, request.getParseStatus(), request.getParseResult());
        return ApiResponse.success("解析结果更新成功");
    }

    /**
     * 触发 AI 文档解析（异步）
     *
     * <p>立即返回，解析在后台执行。前端应轮询 GET /standard-attachment/{id} 检查 parseStatus。</p>
     */
    @PostMapping("/standard-attachment/{id}/parse")
    public ApiResponse<Map<String, String>> parseAttachment(@PathVariable Long id) {
        log.info("POST /api/form/standard-attachment/{}/parse - 触发AI解析", id);
        String status = attachmentService.triggerParse(id);
        return ApiResponse.success(Collections.singletonMap("parseStatus", status));
    }

    /**
     * 确认解析结果，导入为正式标准条目
     *
     * <p>前端将用户评审后的条目列表 { items: [...], catalogId: ... } 提交到此端点。</p>
     * <p>P3-4：入参由 Map 替换为 {@link StandardAttachmentConfirmRequest}，添加 @Valid 校验</p>
     */
    @PostMapping("/standard-attachment/{id}/confirm")
    public ApiResponse<Map<String, Object>> confirmParsedItems(
            @PathVariable Long id, @RequestBody @Valid StandardAttachmentConfirmRequest request) {
        log.info("POST /api/form/standard-attachment/{}/confirm", id);

        String createdBy = request.getCreatedBy() != null ? request.getCreatedBy() : "SYSTEM";
        int imported = attachmentService.confirmParseItems(id, request.getItems(), request.getCatalogId(), createdBy);
        return ApiResponse.success(Collections.singletonMap("imported", imported));
    }

    /**
     * 关联标准条目
     * <p>P3-4：入参由 Map 替换为 {@link StandardAttachmentItemRequest}，添加 @Valid 校验</p>
     */
    @PutMapping("/standard-attachment/{id}/item")
    public ApiResponse<String> updateItemId(@PathVariable Long id,
                                             @RequestBody @Valid StandardAttachmentItemRequest request) {
        log.info("PUT /api/form/standard-attachment/{}/item -> {}", id, request.getItemId());
        attachmentService.updateItemId(id, request.getItemId());
        return ApiResponse.success("关联成功");
    }

    /**
     * 删除附件
     */
    @DeleteMapping("/standard-attachment/{id}")
    public ApiResponse<String> deleteAttachment(@PathVariable Long id) {
        log.info("DELETE /api/form/standard-attachment/{}", id);
        attachmentService.deleteAttachment(id);
        return ApiResponse.success("附件删除成功");
    }

    /**
     * 根据文件名判断文件类型
     */
    private String getFileType(String fileName) {
        if (fileName == null) return null;
        String lower = fileName.toLowerCase();
        if (lower.endsWith(".pdf")) return "PDF";
        if (lower.endsWith(".docx")) return "DOCX";
        return null;
    }
}
