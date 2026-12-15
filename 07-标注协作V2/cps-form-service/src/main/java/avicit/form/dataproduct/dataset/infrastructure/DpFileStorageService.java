package avicit.form.dataproduct.dataset.infrastructure;

import avicit.form.dataproduct.common.exception.DpBizException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * 数据标注平台 V2 文件存储：按 yyyyMM 分片，UUID 重命名。
 *
 * <p>B1 先落本地磁盘；后续可替换为 MinIO/OSS。</p>
 */
@Service
public class DpFileStorageService {

    @Value("${dataproduct.file-dir:./data/dp-files}")
    private String fileDir;

    public Map<String, Object> save(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new DpBizException("DP-400-002", "上传文件为空");
        }
        String original = file.getOriginalFilename() == null ? "file" : file.getOriginalFilename();
        String ext = "";
        int dot = original.lastIndexOf('.');
        if (dot >= 0) {
            ext = original.substring(dot).replaceAll("[^A-Za-z0-9.]", "");
        }
        String month = new SimpleDateFormat("yyyyMM").format(new Date());
        File root = new File(fileDir).getAbsoluteFile();
        File dir = new File(root, month);
        if (!dir.exists() && !dir.mkdirs()) {
            throw new DpBizException("DP-500-002", "附件目录不可写：" + dir.getAbsolutePath());
        }
        String storedName = UUID.randomUUID().toString().replace("-", "") + ext;
        File dest = new File(dir, storedName);
        try {
            file.transferTo(dest);
        } catch (Exception e) {
            throw new DpBizException("DP-500-003", "文件保存失败：" + e.getMessage(), e);
        }
        String relativePath = month + "/" + storedName;
        Map<String, Object> result = new LinkedHashMap<String, Object>();
        result.put("name", original);
        result.put("path", relativePath);
        result.put("url", "/dp-files/" + relativePath);
        result.put("size", file.getSize());
        return result;
    }
}
