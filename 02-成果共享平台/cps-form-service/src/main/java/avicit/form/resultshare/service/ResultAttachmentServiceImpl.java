package avicit.form.resultshare.service;

import avicit.form.resultshare.common.RequestContext;
import avicit.form.resultshare.common.ResultShareException;
import avicit.form.resultshare.common.base.BaseServiceImpl;
import avicit.form.resultshare.dto.FieldTypeEnum;
import avicit.form.resultshare.dto.ResultAttachmentResponse;
import avicit.form.resultshare.dao.ResultAttachmentDao;
import avicit.form.resultshare.dao.ResultRecordDao;
import avicit.form.resultshare.entity.ResultAttachment;
import avicit.form.resultshare.entity.ResultCategory;
import avicit.form.resultshare.entity.ResultFieldDef;
import avicit.form.resultshare.entity.ResultRecord;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * {@link IResultAttachmentService} 实现。
 *
 * 已切换平台 OSS 附件体系（前端直连 /api/oss/uploader/*，2026-09-29 弃用保留）。
 *
 * @author resultshare Team
 * @since 2026-09-23
 * @deprecated 已切换平台 OSS 附件体系（前端直连 /api/oss/uploader/*，2026-09-29 弃用保留）
 */
@Deprecated
@Service
public class ResultAttachmentServiceImpl
        extends BaseServiceImpl<ResultAttachmentDao, ResultAttachment>
        implements IResultAttachmentService {

    private static final String TIME_PATTERN = "yyyy-MM-dd HH:mm:ss";

    /** 允许上传的扩展名（小写，不含点） */
    private static final Set<String> ALLOWED_EXT = new HashSet<String>(Arrays.asList(
            "pdf", "doc", "docx", "xls", "xlsx", "ppt", "pptx",
            "png", "jpg", "jpeg", "gif", "bmp", "txt", "csv", "zip", "rar", "7z"));

    /** 可在线预览的扩展名（本期仅 PDF + 图片，见 §3.2.4） */
    private static final Set<String> PREVIEWABLE_EXT = new HashSet<String>(Arrays.asList(
            "pdf", "png", "jpg", "jpeg"));

    /** 单文件上限：50MB（与 spring.servlet.multipart.max-file-size 一致） */
    private static final long MAX_FILE_SIZE = 50L * 1024 * 1024;

    @Autowired
    private FileStorageService fileStorageService;

    @Autowired
    private IResultCategoryService categoryService;

    @Autowired
    private IResultFieldDefService fieldDefService;

    @Autowired
    private IResultOperationLogService operationLogService;

    @Autowired
    private ResultRecordDao resultRecordDao;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ResultAttachmentResponse upload(Long resultId, String fieldKey, MultipartFile file) {
        if (resultId == null || fieldKey == null || fieldKey.trim().isEmpty()) {
            throw new ResultShareException("记录不存在");
        }
        if (file == null || file.isEmpty()) {
            throw new ResultShareException("文件不存在");
        }
        ResultRecord record = resultRecordDao.selectById(resultId);
        if (record == null || "1".equals(record.getDelFlag())) {
            throw new ResultShareException("记录不存在");
        }

        // 槽位校验：必须是该分类下 ATTACHMENT 类型且启用的字段
        ResultFieldDef slot = findAttachmentSlot(record.getCategoryId(), fieldKey.trim());
        if (slot == null) {
            throw new ResultShareException("记录不存在");
        }

        // 权限：business 端受分类 ALLOW_USER_UPLOAD 约束
        ResultCategory category = categoryService.getById(record.getCategoryId());
        if (!RequestContext.isAdmin()) {
            if (category == null || !"1".equals(category.getAllowUserUpload())) {
                throw new ResultShareException("您没有该操作权限");
            }
        }

        // 文件校验
        String ext = extensionOf(file.getOriginalFilename());
        if (!ALLOWED_EXT.contains(ext)) {
            throw new ResultShareException("不支持的文件类型");
        }
        if (file.getSize() > MAX_FILE_SIZE) {
            throw new ResultShareException("文件大小超过 50MB 限制");
        }

        // 落盘 + 落库
        String storagePath = fileStorageService.store(file, category != null ? category.getCategoryCode() : "other");
        String fileType = ext.toUpperCase(Locale.ROOT);
        ResultAttachment att = new ResultAttachment();
        att.setResultId(resultId);
        att.setCategoryId(record.getCategoryId());
        att.setFieldKey(slot.getFieldKey());
        att.setMaterialName(slot.getFieldName());
        att.setFileName(file.getOriginalFilename());
        att.setFileType(fileType);
        att.setFileSize(file.getSize());
        att.setStoragePath(storagePath);
        att.setUploadBy(RequestContext.currentOperator());
        att.setUploadTime(new SimpleDateFormat(TIME_PATTERN).format(new Date()));
        att.setPreviewable(PREVIEWABLE_EXT.contains(ext) ? "1" : "0");
        att.setDelFlag("0");
        baseMapper.insert(att);

        operationLogService.log("ATTACH_UPLOAD", "ATTACHMENT", att.getId(),
                att.getFileName(), null, att.getStoragePath());
        return ResultAttachmentResponse.from(att);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ResultAttachmentResponse> listByResult(Long resultId) {
        List<ResultAttachmentResponse> out = new ArrayList<ResultAttachmentResponse>();
        if (resultId == null) {
            return out;
        }
        for (ResultAttachment att : baseMapper.selectByResultId(resultId)) {
            out.add(ResultAttachmentResponse.from(att));
        }
        return out;
    }

    @Override
    @Transactional(readOnly = true)
    public ResultAttachment require(Long id) {
        ResultAttachment att = baseMapper.selectById(id);
        if (att == null || "1".equals(att.getDelFlag())) {
            throw new ResultShareException("文件不存在");
        }
        return att;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean delete(Long id) {
        ResultAttachment att = baseMapper.selectById(id);
        if (att == null || "1".equals(att.getDelFlag())) {
            throw new ResultShareException("记录不存在");
        }
        // 权限：business 仅可删自己上传的，admin 放行
        if (!RequestContext.isAdmin()) {
            String current = RequestContext.currentUserId();
            if (current == null || !current.equals(att.getUploadBy())) {
                throw new ResultShareException("您没有该操作权限");
            }
        }
        att.setDelFlag("1");
        boolean ok = baseMapper.updateById(att) > 0;
        if (ok) {
            operationLogService.log("ATTACH_DELETE", "ATTACHMENT", att.getId(),
                    att.getFileName(), null, null);
        }
        return ok;
    }

    private ResultFieldDef findAttachmentSlot(Long categoryId, String fieldKey) {
        for (ResultFieldDef def : fieldDefService.listEnabledByCategory(categoryId)) {
            if (fieldKey.equals(def.getFieldKey())
                    && FieldTypeEnum.isValid(def.getFieldType())
                    && FieldTypeEnum.of(def.getFieldType()).isAttachment()) {
                return def;
            }
        }
        return null;
    }

    private static String extensionOf(String filename) {
        if (filename == null || filename.lastIndexOf('.') < 0) {
            return "";
        }
        return filename.substring(filename.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT);
    }
}
