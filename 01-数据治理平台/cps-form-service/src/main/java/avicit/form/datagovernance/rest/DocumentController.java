package avicit.form.datagovernance.rest;

import avicit.form.datagovernance.common.ApiResponse;
import avicit.form.datagovernance.common.PageResult;
import avicit.form.datagovernance.entity.Document;
import avicit.form.datagovernance.entity.DocumentTag;
import avicit.form.datagovernance.entity.DocumentVersion;
import avicit.form.datagovernance.service.DocumentService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.ServletOutputStream;
import javax.servlet.http.HttpServletResponse;
import java.io.InputStream;
import java.net.URLEncoder;
import java.util.List;
import java.util.Map;

/**
 * 非结构化数据治理 - 文档管理控制器
 *
 * @author datagovernance Team
 */
@RestController
@RequestMapping("/api/form/document")
public class DocumentController {

    private static final Logger log = LoggerFactory.getLogger(DocumentController.class);

    @Autowired
    private DocumentService documentService;

    /**
     * 上传文档
     */
    @PostMapping("/upload")
    public ApiResponse<Document> upload(
            @RequestParam("file") MultipartFile file,
            @RequestParam("docName") String docName,
            @RequestParam("docType") String docType,
            @RequestParam(value = "category", required = false) String category,
            @RequestParam(value = "description", required = false) String description,
            @RequestParam(value = "relatedTable", required = false) String relatedTable,
            @RequestParam(value = "domainId", required = false) Long domainId,
            @RequestParam(value = "createBy", required = false) String createBy) {
        try {
            Document doc = documentService.upload(file, docName, docType,
                    category, description, relatedTable, domainId, createBy);
            return ApiResponse.success(doc, "上传成功");
        } catch (Exception e) {
            log.error("文档上传失败", e);
            return ApiResponse.fail(e.getMessage());
        }
    }

    /**
     * 分页查询文档列表
     */
    @GetMapping("/list")
    public ApiResponse<List<Document>> list(
            @RequestParam(value = "pageNum", defaultValue = "1") int pageNum,
            @RequestParam(value = "pageSize", defaultValue = "20") int pageSize,
            @RequestParam(value = "keyword", required = false) String keyword,
            @RequestParam(value = "docType", required = false) String docType,
            @RequestParam(value = "category", required = false) String category,
            @RequestParam(value = "status", required = false) String status) {
        try {
            PageResult<Document> result = documentService.list(pageNum, pageSize,
                    keyword, docType, category, status);
            return ApiResponse.page(result.getItems(), (int) result.getTotal(), pageNum, pageSize);
        } catch (Exception e) {
            log.error("文档列表查询失败", e);
            return ApiResponse.fail(e.getMessage());
        }
    }

    /**
     * 文档统计（总数 + 按分类数量）
     */
    @GetMapping("/stats")
    public ApiResponse<Map<String, Object>> stats() {
        try {
            return ApiResponse.success(documentService.getStats());
        } catch (Exception e) {
            log.error("文档统计失败", e);
            return ApiResponse.fail(e.getMessage());
        }
    }

    /**
     * 获取文档详情（含版本列表 + 标签）
     */
    @GetMapping("/{id}")
    public ApiResponse<Map<String, Object>> detail(@PathVariable Long id) {
        try {
            Map<String, Object> detail = documentService.getDetail(id);
            if (detail == null) {
                return ApiResponse.fail("文档不存在");
            }
            return ApiResponse.success(detail);
        } catch (Exception e) {
            log.error("获取文档详情失败", e);
            return ApiResponse.fail(e.getMessage());
        }
    }

    /**
     * 删除文档（标记为 INACTIVE）
     */
    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id,
                                     @RequestParam(value = "updateBy", required = false) String updateBy) {
        try {
            documentService.delete(id, updateBy);
            return ApiResponse.success("删除成功");
        } catch (Exception e) {
            log.error("删除文档失败", e);
            return ApiResponse.fail(e.getMessage());
        }
    }

    /**
     * 下载/预览文件流
     */
    @GetMapping("/{id}/file")
    public void download(@PathVariable Long id, HttpServletResponse response) {
        try {
            Document doc = documentService.getDocument(id);
            if (doc == null) {
                response.setStatus(HttpServletResponse.SC_NOT_FOUND);
                response.getWriter().write("文档不存在");
                return;
            }

            InputStream inputStream = documentService.getFileStream(id);

            // 设置响应头
            String fileName = URLEncoder.encode(doc.getDocName(), "UTF-8");
            response.setContentType(MediaType.APPLICATION_OCTET_STREAM_VALUE);
            response.setHeader(HttpHeaders.CONTENT_DISPOSITION,
                    "attachment; filename*=UTF-8''" + fileName);

            ServletOutputStream outputStream = response.getOutputStream();
            byte[] buffer = new byte[8192];
            int bytesRead;
            while ((bytesRead = inputStream.read(buffer)) != -1) {
                outputStream.write(buffer, 0, bytesRead);
            }
            outputStream.flush();
            inputStream.close();
        } catch (Exception e) {
            log.error("文件下载失败: id={}", id, e);
            try {
                response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
                response.getWriter().write("文件下载失败: " + e.getMessage());
            } catch (Exception ignored) {
            }
        }
    }

    /**
     * 上传新版本
     */
    @PostMapping("/{id}/version")
    public ApiResponse<DocumentVersion> uploadVersion(
            @PathVariable Long id,
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "changeNote", required = false) String changeNote,
            @RequestParam(value = "createBy", required = false) String createBy) {
        try {
            DocumentVersion version = documentService.uploadNewVersion(id, file, changeNote, createBy);
            return ApiResponse.success(version, "版本上传成功");
        } catch (Exception e) {
            log.error("版本上传失败", e);
            return ApiResponse.fail(e.getMessage());
        }
    }

    /**
     * 批量保存标签
     */
    @PostMapping("/{id}/tags")
    public ApiResponse<Void> saveTags(@PathVariable Long id,
                                       @RequestBody List<DocumentTag> tags) {
        try {
            documentService.saveTags(id, tags);
            return ApiResponse.success("标签保存成功");
        } catch (Exception e) {
            log.error("标签保存失败", e);
            return ApiResponse.fail(e.getMessage());
        }
    }
}
