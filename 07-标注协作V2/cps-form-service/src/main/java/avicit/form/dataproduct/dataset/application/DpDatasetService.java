package avicit.form.dataproduct.dataset.application;

import avicit.form.dataproduct.common.api.DpPageParam;
import avicit.form.dataproduct.common.api.DpPageResult;
import avicit.form.dataproduct.common.context.DpRequestContext;
import avicit.form.dataproduct.common.exception.DpBizException;
import avicit.form.dataproduct.common.util.DpCodeUtil;
import avicit.form.dataproduct.common.util.DpHashUtil;
import avicit.form.dataproduct.dataset.dao.DpDatasetDao;
import avicit.form.dataproduct.dataset.domain.DpDataset;
import avicit.form.dataproduct.dataset.domain.DpDatasetVersion;
import avicit.form.dataproduct.dataset.domain.DpDatasetVersionItem;
import avicit.form.dataproduct.dataset.domain.DpItem;
import avicit.form.dataproduct.dataset.domain.DpItemVersion;
import avicit.form.dataproduct.dataset.dto.DpDatasetRequest;
import avicit.form.dataproduct.dataset.dto.DpDatasetVersionRequest;
import avicit.form.dataproduct.dataset.dto.DpVersionItemView;
import avicit.form.dataproduct.dataset.infrastructure.DpFileStorageService;
import com.baomidou.dynamic.datasource.annotation.DS;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 数据集 / 版本 / 样本应用服务。
 */
@DS("lcqd")
@Service("dpDatasetService")
public class DpDatasetService {

    private static final Set<String> DATA_TYPES = new LinkedHashSet<String>();

    static {
        DATA_TYPES.add("IMAGE");
        DATA_TYPES.add("TEXT");
        DATA_TYPES.add("AUDIO");
        DATA_TYPES.add("VIDEO");
        DATA_TYPES.add("DOC");
    }

    @Autowired
    private DpDatasetDao datasetDao;

    @Autowired
    private DpFileStorageService fileStorageService;

    public DpPageResult<DpDataset> page(String keyword, String dataType, String status,
                                        Integer pageNum, Integer pageSize) {
        int num = DpPageParam.pageNum(pageNum);
        int size = DpPageParam.pageSize(pageSize);
        List<DpDataset> items = datasetDao.selectDatasetPage(keyword, dataType, status,
                DpPageParam.offset(num, size), size);
        long total = datasetDao.countDataset(keyword, dataType, status);
        return DpPageResult.of(items, total, num, size);
    }

    public DpDataset detail(Long id) {
        return requireDataset(id);
    }

    @Transactional(rollbackFor = Exception.class)
    public DpDataset create(DpDatasetRequest request) {
        DpRequestContext.requireAdmin();
        if (request == null || isBlank(request.getDatasetName())) {
            throw new DpBizException("DP-400-010", "数据集名称不能为空");
        }
        if (isBlank(request.getDataType()) || !DATA_TYPES.contains(request.getDataType())) {
            throw new DpBizException("DP-400-011", "数据类型仅支持 IMAGE/TEXT/AUDIO/VIDEO/DOC");
        }
        String code = isBlank(request.getDatasetCode())
                ? DpCodeUtil.next("DS") : request.getDatasetCode().trim();
        if (datasetDao.countDatasetCode(code, null) > 0) {
            throw new DpBizException("DP-409-010", "数据集编码已存在：" + code);
        }

        DpDataset dataset = new DpDataset();
        dataset.setDatasetCode(code);
        dataset.setDatasetName(request.getDatasetName().trim());
        dataset.setDataType(request.getDataType());
        dataset.setBizType(trim(request.getBizType()));
        dataset.setBizRef(trim(request.getBizRef()));
        dataset.setDescription(request.getDescription());
        dataset.setOwnerId(DpRequestContext.currentUserId());
        dataset.setOwnerName(DpRequestContext.currentUserName());
        dataset.setStatus("ENABLED");
        dataset.setCreateBy(DpRequestContext.currentUserId());
        dataset.setRemark(request.getRemark());
        datasetDao.insertDataset(dataset);
        return datasetDao.selectDatasetById(dataset.getId());
    }

    @Transactional(rollbackFor = Exception.class)
    public void update(Long id, DpDatasetRequest request) {
        DpRequestContext.requireAdmin();
        DpDataset exists = requireDataset(id);
        if (request == null) {
            throw new DpBizException("DP-400-012", "请求体不能为空");
        }
        exists.setDatasetName(isBlank(request.getDatasetName())
                ? exists.getDatasetName() : request.getDatasetName().trim());
        exists.setBizType(request.getBizType() == null ? exists.getBizType() : request.getBizType());
        exists.setBizRef(request.getBizRef() == null ? exists.getBizRef() : request.getBizRef());
        exists.setDescription(request.getDescription() == null
                ? exists.getDescription() : request.getDescription());
        exists.setRemark(request.getRemark() == null ? exists.getRemark() : request.getRemark());
        exists.setUpdateBy(DpRequestContext.currentUserId());
        datasetDao.updateDataset(exists);
    }

    @Transactional(rollbackFor = Exception.class)
    public void disable(Long id) {
        DpRequestContext.requireAdmin();
        DpDataset dataset = requireDataset(id);
        dataset.setStatus("DISABLED");
        dataset.setUpdateBy(DpRequestContext.currentUserId());
        datasetDao.updateDataset(dataset);
    }

    /**
     * 批量追加文本样本。
     */
    @Transactional(rollbackFor = Exception.class)
    public int addTextItems(Long datasetId, List<String> contents) {
        DpRequestContext.requireAdmin();
        DpDataset dataset = requireDataset(datasetId);
        if (!"TEXT".equals(dataset.getDataType())) {
            throw new DpBizException("DP-400-013", "仅文本数据集支持批量文本录入");
        }
        if (contents == null || contents.isEmpty()) {
            throw new DpBizException("DP-400-014", "请至少提供一条文本样本");
        }
        int added = 0;
        for (String content : contents) {
            if (content == null || content.trim().isEmpty()) {
                continue;
            }
            String text = content.trim();
            DpItem item = createItem(datasetId, "TXT-" + System.currentTimeMillis() + "-" + added,
                    "TEXT");
            DpItemVersion version = new DpItemVersion();
            version.setItemId(item.getId());
            version.setVersionNo(1);
            version.setContent(text);
            version.setContentHash(DpHashUtil.sha256(text));
            version.setCreateBy(DpRequestContext.currentUserId());
            datasetDao.insertItemVersion(version);
            datasetDao.updateItemCurrentVersion(item.getId(), version.getId(),
                    DpRequestContext.currentUserId());
            added++;
        }
        if (added == 0) {
            throw new DpBizException("DP-400-015", "没有有效文本内容");
        }
        return added;
    }

    /**
     * 上传文件样本（图片/音频/视频/文档）。
     */
    @Transactional(rollbackFor = Exception.class)
    public int uploadItems(Long datasetId, MultipartFile[] files) {
        DpRequestContext.requireAdmin();
        DpDataset dataset = requireDataset(datasetId);
        if ("TEXT".equals(dataset.getDataType())) {
            throw new DpBizException("DP-400-016", "文本数据集请使用批量文本录入");
        }
        if (files == null || files.length == 0) {
            throw new DpBizException("DP-400-017", "请选择要上传的文件");
        }
        int added = 0;
        for (MultipartFile file : files) {
            if (file == null || file.isEmpty()) {
                continue;
            }
            checkFileType(dataset.getDataType(), file.getOriginalFilename());
            Map<String, Object> stored = fileStorageService.save(file);
            DpItem item = createItem(datasetId, "FILE-" + System.currentTimeMillis() + "-" + added,
                    dataset.getDataType());
            DpItemVersion version = new DpItemVersion();
            version.setItemId(item.getId());
            version.setVersionNo(1);
            version.setFileName((String) stored.get("name"));
            version.setFilePath((String) stored.get("path"));
            version.setFileUrl((String) stored.get("url"));
            version.setFileSize((Long) stored.get("size"));
            version.setMimeType(file.getContentType());
            version.setContentHash(DpHashUtil.sha256((String) stored.get("path")));
            version.setCreateBy(DpRequestContext.currentUserId());
            datasetDao.insertItemVersion(version);
            datasetDao.updateItemCurrentVersion(item.getId(), version.getId(),
                    DpRequestContext.currentUserId());
            added++;
        }
        if (added == 0) {
            throw new DpBizException("DP-400-018", "没有可用的上传文件");
        }
        return added;
    }

    /**
     * 创建数据集版本：默认取全部 ACTIVE 样本，也可指定 itemIds。
     */
    @Transactional(rollbackFor = Exception.class)
    public DpDatasetVersion createVersion(Long datasetId, DpDatasetVersionRequest request) {
        DpRequestContext.requireAdmin();
        requireDataset(datasetId);

        List<DpItem> items;
        if (request != null && request.getItemIds() != null && !request.getItemIds().isEmpty()) {
            items = datasetDao.selectItemsByIds(request.getItemIds());
            if (items.size() != request.getItemIds().size()) {
                throw new DpBizException("DP-400-019", "部分样本不存在或已删除");
            }
            for (DpItem item : items) {
                if (!datasetId.equals(item.getDatasetId())) {
                    throw new DpBizException("DP-400-020", "样本不属于该数据集：" + item.getId());
                }
            }
        } else {
            items = datasetDao.selectActiveItems(datasetId);
        }
        if (items == null || items.isEmpty()) {
            throw new DpBizException("DP-400-021", "数据集没有可用样本");
        }

        int versionNo = datasetDao.selectMaxVersionNo(datasetId) + 1;
        DpDatasetVersion version = new DpDatasetVersion();
        version.setDatasetId(datasetId);
        version.setVersionNo(versionNo);
        version.setVersionName(request == null || isBlank(request.getVersionName())
                ? "v" + versionNo : request.getVersionName().trim());
        version.setStatus("DRAFT");
        version.setItemCount((long) items.size());
        version.setCreateBy(DpRequestContext.currentUserId());
        version.setRemark(request == null ? null : request.getRemark());
        datasetDao.insertVersion(version);

        List<String> hashes = new ArrayList<String>();
        int itemNo = 1;
        for (DpItem item : items) {
            if (item.getCurrentVersionId() == null) {
                throw new DpBizException("DP-400-022", "样本缺少当前版本：" + item.getId());
            }
            DpDatasetVersionItem versionItem = new DpDatasetVersionItem();
            versionItem.setDatasetVersionId(version.getId());
            versionItem.setItemId(item.getId());
            versionItem.setItemVersionId(item.getCurrentVersionId());
            versionItem.setItemNo(itemNo++);
            datasetDao.insertVersionItem(versionItem);
            hashes.add(versionItem.getItemNo() + ":" + item.getCurrentVersionId());
        }
        String contentHash = DpHashUtil.sha256(join(hashes));
        datasetDao.updateVersionHash(version.getId(), contentHash);
        datasetDao.updateDatasetCurrentVersion(datasetId, version.getId(),
                DpRequestContext.currentUserId());
        return datasetDao.selectVersionById(version.getId());
    }

    @Transactional(rollbackFor = Exception.class)
    public DpDatasetVersion freezeVersion(Long datasetId, Long versionId) {
        DpRequestContext.requireAdmin();
        requireDataset(datasetId);
        DpDatasetVersion version = requireVersion(datasetId, versionId);
        if (!"DRAFT".equals(version.getStatus())) {
            throw new DpBizException("DP-409-011", "只有 DRAFT 版本可以冻结");
        }
        int affected = datasetDao.freezeVersion(versionId, DpRequestContext.currentUserId());
        if (affected == 0) {
            throw new DpBizException("DP-409-012", "版本状态已变化，请刷新后重试");
        }
        return datasetDao.selectVersionById(versionId);
    }

    public List<DpDatasetVersion> versions(Long datasetId) {
        requireDataset(datasetId);
        return datasetDao.selectVersions(datasetId);
    }

    public DpPageResult<DpVersionItemView> versionItems(Long datasetId, Long versionId,
                                                       Integer pageNum, Integer pageSize) {
        requireDataset(datasetId);
        requireVersion(datasetId, versionId);
        int num = DpPageParam.pageNum(pageNum);
        int size = DpPageParam.pageSize(pageSize);
        List<DpVersionItemView> items = datasetDao.selectVersionItemsPage(versionId,
                DpPageParam.offset(num, size), size);
        long total = datasetDao.countVersionItems(versionId);
        return DpPageResult.of(items, total, num, size);
    }

    public DpPageResult<DpVersionItemView> items(Long datasetId, String keyword,
                                                 Integer pageNum, Integer pageSize) {
        requireDataset(datasetId);
        int num = DpPageParam.pageNum(pageNum);
        int size = DpPageParam.pageSize(pageSize);
        List<DpVersionItemView> items = datasetDao.selectItemsPage(datasetId, keyword,
                DpPageParam.offset(num, size), size);
        long total = datasetDao.countItems(datasetId, keyword);
        return DpPageResult.of(items, total, num, size);
    }

    @Transactional(rollbackFor = Exception.class)
    public void deleteItem(Long itemId) {
        DpRequestContext.requireAdmin();
        DpItem item = datasetDao.selectItemById(itemId);
        if (item == null) {
            throw new DpBizException("DP-404-010", "样本不存在");
        }
        if (datasetDao.countVersionRefs(itemId) > 0) {
            throw new DpBizException("DP-409-013", "样本已被数据集版本引用，不能删除");
        }
        datasetDao.updateItemStatus(itemId, "DELETED", DpRequestContext.currentUserId());
    }

    // ---------------------------------------------------------------

    private DpItem createItem(Long datasetId, String itemKey, String dataType) {
        DpItem item = new DpItem();
        item.setDatasetId(datasetId);
        item.setItemKey(itemKey);
        item.setDataType(dataType);
        item.setStatus("ACTIVE");
        item.setCreateBy(DpRequestContext.currentUserId());
        datasetDao.insertItem(item);
        return item;
    }

    private DpDataset requireDataset(Long id) {
        DpDataset dataset = datasetDao.selectDatasetById(id);
        if (dataset == null) {
            throw new DpBizException("DP-404-011", "数据集不存在");
        }
        return dataset;
    }

    private DpDatasetVersion requireVersion(Long datasetId, Long versionId) {
        DpDatasetVersion version = datasetDao.selectVersionById(versionId);
        if (version == null || !datasetId.equals(version.getDatasetId())) {
            throw new DpBizException("DP-404-012", "数据集版本不存在");
        }
        return version;
    }

    private void checkFileType(String dataType, String fileName) {
        String name = fileName == null ? "" : fileName.toLowerCase();
        boolean ok;
        if ("IMAGE".equals(dataType)) {
            ok = name.endsWith(".jpg") || name.endsWith(".jpeg") || name.endsWith(".png")
                    || name.endsWith(".webp") || name.endsWith(".bmp")
                    || name.endsWith(".tif") || name.endsWith(".tiff") || name.endsWith(".svg");
        } else if ("AUDIO".equals(dataType)) {
            ok = name.endsWith(".mp3") || name.endsWith(".wav")
                    || name.endsWith(".m4a") || name.endsWith(".ogg");
        } else if ("VIDEO".equals(dataType)) {
            ok = name.endsWith(".mp4") || name.endsWith(".webm") || name.endsWith(".mov");
        } else if ("DOC".equals(dataType)) {
            ok = name.endsWith(".pdf") || name.endsWith(".xls") || name.endsWith(".xlsx")
                    || name.endsWith(".doc") || name.endsWith(".docx")
                    || name.endsWith(".txt") || name.endsWith(".md") || name.endsWith(".csv");
        } else {
            ok = true;
        }
        if (!ok) {
            throw new DpBizException("DP-400-023",
                    "文件类型与数据集不匹配：" + fileName + "（" + formatHint(dataType) + "）");
        }
    }

    private String formatHint(String dataType) {
        if ("IMAGE".equals(dataType)) {
            return "图片支持 JPG/JPEG/PNG/WEBP/BMP/TIF/TIFF/SVG";
        }
        if ("AUDIO".equals(dataType)) {
            return "音频支持 MP3/WAV/M4A/OGG";
        }
        if ("VIDEO".equals(dataType)) {
            return "视频支持 MP4/WEBM/MOV";
        }
        if ("DOC".equals(dataType)) {
            return "文档支持 PDF/XLS/XLSX/DOC/DOCX/TXT/MD/CSV";
        }
        if ("TEXT".equals(dataType)) {
            return "文本数据集请使用批量文本录入";
        }
        return "请检查文件类型";
    }

    private String join(List<String> values) {
        StringBuilder sb = new StringBuilder();
        for (String value : values) {
            sb.append(value).append('\n');
        }
        return sb.toString();
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    private String trim(String value) {
        return value == null || value.trim().isEmpty() ? null : value.trim();
    }
}
