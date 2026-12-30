package avicit.form.dataproduct.common.storage;

import avicit.form.dataproduct.common.context.DpRequestContext;
import avicit.form.dataproduct.common.exception.DpBizException;
import avicit.form.dataproduct.common.util.DpHashUtil;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestTemplate;

import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;

/**
 * 标注平台统一 OSS 附件存储：后端生成文件（发布物/训练包/知识包/评测集）统一上传平台附件库。
 * 对应平台接口：POST /api/oss/uploader/upload/v1（saveType=DataBase，文件落 SYS_ATTACHMENT）。
 */
@Service
public class DpOssStorageService {

    @Value("${avicit.rest.restConfig.system.host:http://127.0.0.1:10011}")
    private String platformHost;

    private final ObjectMapper objectMapper = new ObjectMapper();

    public UploadResult upload(String tableName, String formId, String elementId,
                               String fileName, byte[] bytes) {
        if (bytes == null) {
            throw new DpBizException("DP-500-012", "上传附件库失败：文件内容为空");
        }
        try {
            String base = baseHost();
            String url = base + "/api/oss/uploader/upload/v1";
            final String storedName = fileName == null || fileName.trim().isEmpty() ? "artifact.bin" : fileName.trim();
            MultiValueMap<String, Object> form = new LinkedMultiValueMap<String, Object>();
            ByteArrayResource resource = new ByteArrayResource(bytes) {
                @Override
                public String getFilename() {
                    return storedName;
                }
            };
            form.add("file", resource);
            form.add("formId", formId == null ? "" : formId);
            form.add("tableName", tableName == null ? "DP_ARTIFACT" : tableName);
            form.add("elementId", elementId == null ? "" : elementId);
            form.add("allowEncry", "0");
            form.add("fileName", storedName);
            form.add("saveType", "DataBase");
            form.add("secretLevel", "0");
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.MULTIPART_FORM_DATA);
            setEncodedHeader(headers, "X-User-Id", DpRequestContext.currentUserId());
            setEncodedHeader(headers, "X-User-Name", DpRequestContext.currentUserName());
            headers.set("X-Platform", "admin");
            SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
            factory.setConnectTimeout(10000);
            factory.setReadTimeout(120000);
            RestTemplate restTemplate = new RestTemplate(factory);
            ResponseEntity<String> response = restTemplate.postForEntity(
                    url, new HttpEntity<MultiValueMap<String, Object>>(form, headers), String.class);
            JsonNode node = objectMapper.readTree(response.getBody() == null ? "{}" : response.getBody());
            String retCode = node.path("retCode").asText("");
            if (!"200".equals(retCode)) {
                String msg = node.path("errorDesc").asText("");
                if (msg == null || msg.trim().isEmpty()) {
                    msg = node.path("message").asText("OSS 返回异常");
                }
                throw new DpBizException("DP-500-012", "上传附件库失败：" + msg);
            }
            String fileId = node.path("responseBody").asText("");
            if (fileId == null || fileId.trim().isEmpty()) {
                throw new DpBizException("DP-500-012", "上传附件库失败：未返回附件标识");
            }
            UploadResult result = new UploadResult();
            result.setFileId(fileId.trim());
            result.setFileName(storedName);
            result.setFileSize((long) bytes.length);
            result.setChecksum(DpHashUtil.sha256(bytes));
            result.setFilePath("/api/oss/uploader/preview/" + fileId.trim() + "/v1");
            return result;
        } catch (DpBizException e) {
            throw e;
        } catch (Exception e) {
            throw new DpBizException("DP-500-012", "上传附件库失败：" + e.getMessage());
        }
    }

    /**
     * 删除平台 OSS 附件（用于重新生成/清理旧制品时回收文件）。
     */
    public void delete(String fileId) {
        if (fileId == null || fileId.trim().isEmpty()) {
            return;
        }
        try {
            String url = baseHost() + "/api/oss/uploader/delete/v1";
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(new MediaType("text", "plain", java.nio.charset.StandardCharsets.UTF_8));
            setEncodedHeader(headers, "X-User-Id", DpRequestContext.currentUserId());
            setEncodedHeader(headers, "X-User-Name", DpRequestContext.currentUserName());
            headers.set("X-Platform", "admin");
            SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
            factory.setConnectTimeout(5000);
            factory.setReadTimeout(15000);
            RestTemplate restTemplate = new RestTemplate(factory);
            restTemplate.postForEntity(url, new HttpEntity<String>(fileId.trim(), headers), String.class);
        } catch (Exception ignored) {
            // 清理失败不影响主流程
        }
    }

    private String baseHost() {
        String base = platformHost == null ? "" : platformHost.trim();
        while (base.endsWith("/")) {
            base = base.substring(0, base.length() - 1);
        }
        return base;
    }

    private void setEncodedHeader(HttpHeaders headers, String name, String value) {
        if (value == null || value.trim().isEmpty()) {
            return;
        }
        try {
            headers.set(name, URLEncoder.encode(value, "UTF-8"));
        } catch (UnsupportedEncodingException ignored) {
            headers.set(name, value);
        }
    }

    public static class UploadResult {
        private String fileId;
        private String fileName;
        private String filePath;
        private Long fileSize;
        private String checksum;

        public String getFileId() {
            return fileId;
        }

        public void setFileId(String fileId) {
            this.fileId = fileId;
        }

        public String getFileName() {
            return fileName;
        }

        public void setFileName(String fileName) {
            this.fileName = fileName;
        }

        public String getFilePath() {
            return filePath;
        }

        public void setFilePath(String filePath) {
            this.filePath = filePath;
        }

        public Long getFileSize() {
            return fileSize;
        }

        public void setFileSize(Long fileSize) {
            this.fileSize = fileSize;
        }

        public String getChecksum() {
            return checksum;
        }

        public void setChecksum(String checksum) {
            this.checksum = checksum;
        }
    }
}
