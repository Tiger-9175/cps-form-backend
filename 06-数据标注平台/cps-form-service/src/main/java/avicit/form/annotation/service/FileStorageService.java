package avicit.form.annotation.service;

import avicit.form.annotation.common.BizException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * 附件存储：磁盘 + 相对 URL（对齐宿主 FileStorageService 范式）。
 *
 * <p>落盘路径：{@code ${annotation.file-dir}/yyyyMM/{uuid}.{ext}}，
 * 对外 URL：{@code /an-files/yyyyMM/{uuid}.{ext}}，由 WebConfig 做静态映射。</p>
 */
/**
 * 独立 Bean 名，避免与宿主 datagovernance / resultshare 的 FileStorageService 冲突。
 */
@Service("anFileStorageService")
public class FileStorageService {

    @Value("${annotation.file-dir:./data/annotation-files}")
    private String fileDir;

    @Value("${annotation.max-file-size:104857600}")
    private long maxFileSize;

    /**
     * 保存上传文件。
     *
     * @return url / path / name / size / mimeType / width / height
     */
    public Map<String, Object> save(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BizException("上传文件为空");
        }
        if (file.getSize() > maxFileSize) {
            throw new BizException("文件超过上限 " + (maxFileSize / 1024 / 1024) + "MB");
        }

        String original = file.getOriginalFilename() == null ? "file" : file.getOriginalFilename();
        String ext = extensionOf(original);
        if (ext.isEmpty()) {
            ext = guessExt(file.getContentType());
        }
        String month = new SimpleDateFormat("yyyyMM").format(new Date());
        String fileName = UUID.randomUUID().toString().replace("-", "") + "." + ext;
        String relative = month + "/" + fileName;

        // 相对路径必须解析为绝对路径：Servlet 的 transferTo 对相对 File 可能落到容器临时目录
        File dir = new File(new File(fileDir).getAbsoluteFile(), month);
        if (!dir.exists() && !dir.mkdirs()) {
            throw new BizException("附件目录不可写：" + dir.getAbsolutePath());
        }
        File dest = new File(dir, fileName);

        try {
            file.transferTo(dest);
        } catch (IOException e) {
            throw new BizException("附件保存失败：" + e.getMessage(), e);
        }

        Map<String, Object> result = new LinkedHashMap<String, Object>();
        result.put("url", "/an-files/" + relative);
        result.put("path", relative);
        result.put("name", original);
        result.put("size", file.getSize());
        result.put("mimeType", file.getContentType());
        result.put("file", dest);

        // 图片尽量解析宽高；SVG 等 ImageIO 不支持的类型忽略
        String mime = file.getContentType();
        if (mime != null && mime.startsWith("image/")) {
            try {
                byte[] bytes = file.getBytes();
                BufferedImage image = ImageIO.read(new ByteArrayInputStream(bytes));
                if (image != null) {
                    result.put("width", image.getWidth());
                    result.put("height", image.getHeight());
                }
            } catch (Exception ignore) {
                // 非位图（SVG/WebP）不阻塞上传
            }
        }
        return result;
    }

    /** 取扩展名（不依赖 commons-io，避免给宿主新增依赖） */
    private String extensionOf(String name) {
        int dot = name.lastIndexOf('.');
        int sep = Math.max(name.lastIndexOf('/'), name.lastIndexOf('\\'));
        if (dot <= sep + 1 || dot == name.length() - 1) {
            return "";
        }
        return name.substring(dot + 1).toLowerCase();
    }

    private String guessExt(String mime) {
        if (mime == null) {
            return "bin";
        }
        if (mime.contains("jpeg")) {
            return "jpg";
        }
        if (mime.contains("png")) {
            return "png";
        }
        if (mime.contains("svg")) {
            return "svg";
        }
        if (mime.contains("mpeg")) {
            return "mp3";
        }
        if (mime.contains("wav")) {
            return "wav";
        }
        if (mime.contains("mp4")) {
            return "mp4";
        }
        if (mime.startsWith("text/")) {
            return "txt";
        }
        return "bin";
    }
}
