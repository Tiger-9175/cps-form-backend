package avicit.form.resultshare.service;

import avicit.form.resultshare.common.ResultShareException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.util.UUID;

/**
 * 本地文件存储服务实现（磁盘 + 相对路径）。
 *
 * <p>代码自数据治理平台 {@code avicit.form.datagovernance.service.LocalFileStorageServiceImpl}
 * 原样迁移（仅改包名与配置前缀），对应 02-架构设计 §3.2.1。</p>
 *
 * 已切换平台 OSS 附件体系（前端直连 /api/oss/uploader/*，2026-09-29 弃用保留）。
 *
 * @author resultshare Team
 * @since 2026-09-23
 * @deprecated 已切换平台 OSS 附件体系（前端直连 /api/oss/uploader/*，2026-09-29 弃用保留）
 */
@Deprecated
@Service("rsLocalFileStorageServiceImpl")
public class LocalFileStorageServiceImpl implements FileStorageService {

    private static final Logger log = LoggerFactory.getLogger(LocalFileStorageServiceImpl.class);

    /** 存储根目录（对齐 dg 的 data-governance.document.upload-dir） */
    @Value("${result-share.document.upload-dir:./data/result-documents}")
    private String uploadDir;

    /**
     * 解析并规范化存储根目录（绝对路径）。
     *
     * <p>部署到 web 容器（Tomcat）时，相对路径会基于容器的当前工作目录解析，
     * 且 createDirectories 与 transferTo 可能解析出不一致的实际路径，
     * 导致「系统找不到指定的路径」。统一使用绝对路径根可确保读写一致。</p>
     */
    private Path resolveRoot() {
        return Paths.get(uploadDir).toAbsolutePath().normalize();
    }

    @Override
    public String store(MultipartFile file, String category) {
        if (file == null || file.isEmpty()) {
            throw new ResultShareException("上传文件不能为空");
        }
        try {
            String originalFilename = file.getOriginalFilename();
            String extension = "";
            if (originalFilename != null && originalFilename.contains(".")) {
                extension = originalFilename.substring(originalFilename.lastIndexOf("."));
            }

            LocalDate now = LocalDate.now();
            String subDir = (category != null ? category : "other") + File.separator
                    + now.getYear() + File.separator
                    + String.format("%02d", now.getMonthValue());

            Path filePath = resolveRoot().resolve(subDir).resolve(UUID.randomUUID().toString() + extension);
            Files.createDirectories(filePath.getParent());
            file.transferTo(filePath.toFile());

            String relativePath = subDir + File.separator + filePath.getFileName();
            log.info("文件存储成功: {}", filePath);
            return relativePath;
        } catch (IOException e) {
            log.error("文件存储失败", e);
            throw new ResultShareException("文件存储失败: " + e.getMessage());
        }
    }

    @Override
    public InputStream read(String filePath) {
        try {
            Path fullPath = resolveRoot().resolve(filePath);
            File file = fullPath.toFile();
            if (!file.exists()) {
                throw new ResultShareException("文件不存在");
            }
            return new FileInputStream(file);
        } catch (IOException e) {
            log.error("读取文件失败: {}", filePath, e);
            throw new ResultShareException("读取文件失败: " + e.getMessage());
        }
    }

    @Override
    public void delete(String filePath) {
        if (filePath == null || filePath.isEmpty()) {
            return;
        }
        try {
            Path fullPath = resolveRoot().resolve(filePath);
            Files.deleteIfExists(fullPath);
            log.info("文件删除成功: {}", filePath);
        } catch (IOException e) {
            log.warn("文件删除失败: {}", filePath, e);
        }
    }
}
