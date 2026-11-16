package avicit.form.datagovernance.service;

import avicit.form.datagovernance.common.PageResult;
import avicit.form.datagovernance.dao.DocumentDao;
import avicit.form.datagovernance.dao.DocumentTagDao;
import avicit.form.datagovernance.dao.DocumentVersionDao;
import avicit.form.datagovernance.entity.Document;
import avicit.form.datagovernance.entity.DocumentTag;
import avicit.form.datagovernance.entity.DocumentVersion;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import com.baomidou.dynamic.datasource.annotation.DS;

/**
 * 文档管理服务
 *
 * @author datagovernance Team
 */
@Service
@DS("lcqd")
public class DocumentService {

    @Autowired
    private DocumentDao documentDao;

    @Autowired
    private DocumentVersionDao documentVersionDao;

    @Autowired
    private DocumentTagDao documentTagDao;

    @Autowired
    private FileStorageService fileStorageService;

    private static final SimpleDateFormat DATE_FORMAT = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");

    /**
     * 上传文档（保存文件 + 写入数据库）
     */
    @Transactional
    public Document upload(MultipartFile file, String docName, String docType,
                           String category, String description, String relatedTable,
                           Long domainId, String createBy) {

        String filePath = fileStorageService.store(file, category);
        long fileSize = file.getSize();
        String fileHash = calculateFileHash(file);

        Document doc = new Document();
        doc.setId(nextDocId());
        doc.setDocName(docName);
        doc.setDocType(docType.toUpperCase());
        doc.setFilePath(filePath);
        doc.setFileSize(fileSize);
        doc.setFileHash(fileHash);
        doc.setDomainId(domainId);
        doc.setCategory(category);
        doc.setDescription(description);
        doc.setRelatedTable(relatedTable);
        doc.setStatus("ACTIVE");
        doc.setCurrentVersion(1);
        doc.setCreateTime(currentTime());
        doc.setCreateBy(createBy);

        documentDao.insert(doc);

        // 创建初始版本记录
        DocumentVersion version = new DocumentVersion();
        version.setId(nextVersionId());
        version.setDocumentId(doc.getId());
        version.setVersionNo(1);
        version.setFilePath(filePath);
        version.setFileSize(fileSize);
        version.setFileHash(fileHash);
        version.setChangeNote("初始版本");
        version.setCreateTime(currentTime());
        version.setCreateBy(createBy);
        documentVersionDao.insert(version);

        return doc;
    }

    /**
     * 上传文档新版本
     */
    @Transactional
    public DocumentVersion uploadNewVersion(Long documentId, MultipartFile file,
                                             String changeNote, String createBy) {
        Document doc = documentDao.selectById(documentId);
        if (doc == null) {
            throw new RuntimeException("文档不存在: " + documentId);
        }

        int maxVersionNo = documentVersionDao.getMaxVersionNo(documentId);
        int newVersionNo = maxVersionNo + 1;

        String filePath = fileStorageService.store(file, doc.getCategory());
        long fileSize = file.getSize();
        String fileHash = calculateFileHash(file);

        DocumentVersion version = new DocumentVersion();
        version.setId(nextVersionId());
        version.setDocumentId(documentId);
        version.setVersionNo(newVersionNo);
        version.setFilePath(filePath);
        version.setFileSize(fileSize);
        version.setFileHash(fileHash);
        version.setChangeNote(changeNote != null ? changeNote : "");
        version.setCreateTime(currentTime());
        version.setCreateBy(createBy);
        documentVersionDao.insert(version);

        // 更新文档主表
        doc.setFilePath(filePath);
        doc.setFileSize(fileSize);
        doc.setFileHash(fileHash);
        doc.setCurrentVersion(newVersionNo);
        doc.setUpdateTime(currentTime());
        doc.setUpdateBy(createBy);
        documentDao.update(doc);

        return version;
    }

    /**
     * 分页查询文档列表
     */
    public PageResult<Document> list(int pageNum, int pageSize,
                                      String keyword, String docType,
                                      String category, String status) {
        int offset = (pageNum - 1) * pageSize;
        List<Document> items = documentDao.selectList(keyword, docType, category, status, offset, pageSize);
        int total = documentDao.count(keyword, docType, category, status);
        return new PageResult<>(items, total, pageNum, pageSize);
    }

    /**
     * 文档统计（总数）
     */
    public Map<String, Object> getStats() {
        Map<String, Object> stats = new HashMap<>();
        stats.put("total", documentDao.count(null, null, null, null));
        return stats;
    }

    /**
     * 获取文档详情（含版本列表 + 标签）
     */
    public Map<String, Object> getDetail(Long id) {
        Document doc = documentDao.selectById(id);
        if (doc == null) {
            return null;
        }
        List<DocumentVersion> versions = documentVersionDao.selectByDocumentId(id);
        List<DocumentTag> tags = documentTagDao.selectByDocumentId(id);

        Map<String, Object> result = new HashMap<>();
        result.put("document", doc);
        result.put("versions", versions);
        result.put("tags", tags);
        return result;
    }

    /**
     * 删除文档（标记 INACTIVE）
     */
    @Transactional
    public void delete(Long id, String updateBy) {
        Document doc = documentDao.selectById(id);
        if (doc == null) {
            throw new RuntimeException("文档不存在: " + id);
        }
        documentDao.deleteById(id, currentTime(), updateBy);
    }

    /**
     * 下载/预览文件流
     */
    public InputStream getFileStream(Long id) {
        Document doc = documentDao.selectById(id);
        if (doc == null) {
            throw new RuntimeException("文档不存在: " + id);
        }
        return fileStorageService.read(doc.getFilePath());
    }

    /**
     * 批量保存标签
     */
    @Transactional
    public void saveTags(Long documentId, List<DocumentTag> tags) {
        documentTagDao.deleteByDocumentId(documentId);
        if (tags != null) {
            for (DocumentTag tag : tags) {
                tag.setId(nextTagId());
                tag.setDocumentId(documentId);
                documentTagDao.insert(tag);
            }
        }
    }

    /**
     * 获取文档实体（供下载使用）
     */
    public Document getDocument(Long id) {
        return documentDao.selectById(id);
    }

    // ==================== 辅助方法 ====================

    private String currentTime() {
        return DATE_FORMAT.format(new Date());
    }

    private long nextDocId() {
        return System.currentTimeMillis();
    }

    private long nextVersionId() {
        return System.currentTimeMillis() + 1;
    }

    private long nextTagId() {
        return System.currentTimeMillis() + 2;
    }

    private String calculateFileHash(MultipartFile file) {
        try {
            java.security.MessageDigest md = java.security.MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest(file.getBytes());
            StringBuilder sb = new StringBuilder();
            for (byte b : digest) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (Exception e) {
            return "";
        }
    }
}
