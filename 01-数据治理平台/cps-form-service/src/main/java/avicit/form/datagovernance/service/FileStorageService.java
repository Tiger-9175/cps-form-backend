package avicit.form.datagovernance.service;

import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;

/**
 * 文件存储服务接口
 *
 * @author datagovernance Team
 */
public interface FileStorageService {

    /**
     * 存储文件到磁盘
     *
     * @param file     上传的文件
     * @param category 文档分类
     * @return 文件存储路径（相对路径）
     */
    String store(MultipartFile file, String category);

    /**
     * 读取文件流
     *
     * @param filePath 文件存储路径
     * @return 文件输入流
     */
    InputStream read(String filePath);

    /**
     * 删除文件
     *
     * @param filePath 文件存储路径
     */
    void delete(String filePath);
}
