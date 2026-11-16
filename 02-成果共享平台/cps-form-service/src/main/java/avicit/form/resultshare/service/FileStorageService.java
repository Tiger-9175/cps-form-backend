package avicit.form.resultshare.service;

import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;

/**
 * 文件存储服务接口。
 *
 * <p>代码自数据治理平台 {@code avicit.form.datagovernance.service.FileStorageService}
 * 原样迁移（仅改包名），对应 02-架构设计 §3.2.1。</p>
 *
 * 已切换平台 OSS 附件体系（前端直连 /api/oss/uploader/*，2026-09-29 弃用保留）。
 *
 * @author resultshare Team
 * @since 2026-09-23
 * @deprecated 已切换平台 OSS 附件体系（前端直连 /api/oss/uploader/*，2026-09-29 弃用保留）
 */
@Deprecated
public interface FileStorageService {

    /**
     * 存储文件到磁盘。
     *
     * @param file     上传的文件
     * @param category 文档分类（落盘首层目录）
     * @return 文件存储路径（相对路径 {@code {category}/{yyyy}/{MM}/{uuid}.{ext}}）
     */
    String store(MultipartFile file, String category);

    /**
     * 读取文件流。
     *
     * @param filePath 文件存储路径（相对路径）
     * @return 文件输入流
     */
    InputStream read(String filePath);

    /**
     * 删除文件。
     *
     * @param filePath 文件存储路径（相对路径）
     */
    void delete(String filePath);
}
