package avicit.form.datagovernance.service;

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
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.util.UUID;

/**
 * 本地文件存储服务实现
 *
 * @author datagovernance Team
 */
@Service("dgLocalFileStorageServiceImpl")
public class LocalFileStorageServiceImpl implements FileStorageService {

    private static final Logger log = LoggerFactory.getLogger(LocalFileStorageServiceImpl.class);

    @Value("${data-governance.document.upload-dir:./data/documents}")
    private String uploadDir;

    /**
     * 解析并规范化存储根目录（绝对路径）。
     *
     * <p>部署到 web 容器（Tomcat）时，相对路径会基于容器的当前工作目录（如
     * work/Tomcat/localhost/ROOT）解析，且 createDirectories 与 transferTo
     * 可能解析出不一致的实际路径，导致「系统找不到指定的路径」。
     * 统一使用绝对路径根可确保读写一致、目录可靠创建。</p>
     */
    private Path resolveRoot() {
        return Paths.get(uploadDir).toAbsolutePath().normalize();
    }

    @Override
    public String store(MultipartFile file, String category) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("上传文件不能为空");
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
            Path dirPath = filePath.getParent();
            Files.createDirectories(dirPath);

            file.transferTo(filePath.toFile());

            String relativePath = subDir + File.separator + filePath.getFileName();
            log.info("文件存储成功: {}", filePath);
            return relativePath;
        } catch (IOException e) {
            log.error("文件存储失败", e);
            throw new RuntimeException("文件存储失败: " + e.getMessage(), e);
        }
    }

    @Override
    public InputStream read(String filePath) {
        try {
            Path fullPath = resolveRoot().resolve(filePath);
            File file = fullPath.toFile();
            if (!file.exists()) {
                throw new RuntimeException("文件不存在: " + filePath);
            }
            return new FileInputStream(file);
        } catch (IOException e) {
            log.error("读取文件失败: {}", filePath, e);
            throw new RuntimeException("读取文件失败: " + e.getMessage(), e);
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
