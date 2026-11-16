package avicit.form.resultshare.rest;

import avicit.form.resultshare.common.ApiResponse;
import avicit.form.resultshare.common.ResultShareException;
import avicit.form.resultshare.dto.ResultAttachmentResponse;
import avicit.form.resultshare.entity.ResultAttachment;
import avicit.form.resultshare.service.FileStorageService;
import avicit.form.resultshare.service.IResultAttachmentService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.util.StreamUtils;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletResponse;
import java.io.InputStream;
import java.net.URLEncoder;
import java.util.List;

/**
 * 成果附件接口（对应 §7.1 #30–34、§3.2.3）。
 *
 * 已切换平台 OSS 附件体系（前端直连 /api/oss/uploader/*，2026-09-29 弃用保留）。
 *
 * @author resultshare Team
 * @since 2026-09-23
 * @deprecated 已切换平台 OSS 附件体系（前端直连 /api/oss/uploader/*，2026-09-29 弃用保留）
 */
@Deprecated
@RestController
@RequestMapping("/api/form/result-attachment")
public class ResultAttachmentController {

    @Autowired
    private IResultAttachmentService attachmentService;

    @Autowired
    private FileStorageService fileStorageService;

    /** #30 上传（槽位=材料类别） */
    @PostMapping("/upload")
    public ApiResponse<ResultAttachmentResponse> upload(@RequestParam("file") MultipartFile file,
                                                        @RequestParam("resultId") Long resultId,
                                                        @RequestParam("fieldKey") String fieldKey) {
        return ApiResponse.success(attachmentService.upload(resultId, fieldKey, file), "上传成功");
    }

    /** #31 按成果列附件 */
    @GetMapping("/list")
    public ApiResponse<List<ResultAttachmentResponse>> list(@RequestParam Long resultId) {
        return ApiResponse.success(attachmentService.listByResult(resultId));
    }

    /** #32 下载（attachment; 中文名不乱码） */
    @GetMapping("/{id}/download")
    public void download(@PathVariable Long id, HttpServletResponse response) {
        stream(id, response, true);
    }

    /** #33 在线预览（inline；PDF/图片内联，其它仍回流，前端据 FILE_TYPE 降级） */
    @GetMapping("/{id}/preview")
    public void preview(@PathVariable Long id, HttpServletResponse response) {
        stream(id, response, false);
    }

    /** #34 软删（权限见 §3.2.5） */
    @DeleteMapping("/{id}")
    public ApiResponse<?> delete(@PathVariable Long id) {
        return attachmentService.delete(id) ? ApiResponse.success("删除成功") : ApiResponse.fail("删除失败");
    }

    private void stream(Long id, HttpServletResponse response, boolean attachment) {
        ResultAttachment att = attachmentService.require(id);
        response.setContentType(contentTypeOf(att.getFileType()));
        String disposition = attachment ? "attachment" : "inline";
        try {
            String fileName = URLEncoder.encode(att.getFileName(), "UTF-8");
            response.setHeader(HttpHeaders.CONTENT_DISPOSITION, disposition + "; filename*=UTF-8''" + fileName);
            InputStream in = fileStorageService.read(att.getStoragePath());
            try {
                StreamUtils.copy(in, response.getOutputStream());
            } finally {
                in.close();
            }
        } catch (ResultShareException e) {
            throw e;
        } catch (Exception e) {
            throw new ResultShareException("文件不存在");
        }
    }

    private static String contentTypeOf(String fileType) {
        String t = fileType == null ? "" : fileType.toUpperCase();
        if ("PDF".equals(t)) {
            return "application/pdf";
        }
        if ("PNG".equals(t)) {
            return "image/png";
        }
        if ("JPG".equals(t) || "JPEG".equals(t)) {
            return "image/jpeg";
        }
        if ("GIF".equals(t)) {
            return "image/gif";
        }
        if ("BMP".equals(t)) {
            return "image/bmp";
        }
        if ("TXT".equals(t) || "CSV".equals(t)) {
            return "text/plain;charset=UTF-8";
        }
        return "application/octet-stream";
    }
}
