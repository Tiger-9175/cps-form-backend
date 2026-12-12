package avicit.form.annotation.service;

import com.baomidou.dynamic.datasource.annotation.DS;

import avicit.form.annotation.common.BizException;
import avicit.form.annotation.common.CodeUtil;
import avicit.form.annotation.common.PageParam;
import avicit.form.annotation.common.PageResult;
import avicit.form.annotation.common.RequestContext;
import avicit.form.annotation.dao.DatasetDao;
import avicit.form.annotation.dto.DatasetRequest;
import avicit.form.annotation.entity.AnDataset;
import avicit.form.annotation.entity.AnDatasetItem;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 数据集与样本服务：样本按序号编目，删除受"已被任务引用"保护。
 */
@DS("lcqd")
@Service("andatasetService")
public class DatasetService {

    @Autowired
    private DatasetDao datasetDao;

    @Autowired
    private FileStorageService fileStorageService;

    @Autowired
    private ImagePreviewService imagePreviewService;

    @Autowired
    private LogService logService;

    public PageResult<AnDataset> page(String keyword, String dataType, String status,
                                      Integer pageNum, Integer pageSize) {
        int num = PageParam.pageNum(pageNum);
        int size = PageParam.pageSize(pageSize);
        List<AnDataset> rows = datasetDao.selectPage(keyword, dataType, status,
                PageParam.offset(num, size), size);
        return new PageResult<AnDataset>(rows, datasetDao.selectCount(keyword, dataType, status), num, size);
    }

    public List<AnDataset> list(String dataType) {
        return datasetDao.selectList(dataType);
    }

    public AnDataset detail(Long id) {
        AnDataset dataset = datasetDao.selectById(id);
        if (dataset == null) {
            throw new BizException("数据集不存在或已删除");
        }
        return dataset;
    }

    @Transactional(rollbackFor = Exception.class)
    public AnDataset create(DatasetRequest request) {
        if (request == null || isBlank(request.getDatasetName())) {
            throw new BizException("数据集名称不能为空");
        }
        if (isBlank(request.getDataType())) {
            throw new BizException("数据类型不能为空");
        }
        String code = isBlank(request.getDatasetCode()) ? CodeUtil.next("DS") : request.getDatasetCode().trim();
        if (datasetDao.countByCode(code, null) > 0) {
            throw new BizException("数据集编码已存在：" + code);
        }

        AnDataset dataset = new AnDataset();
        dataset.setDatasetCode(code);
        dataset.setDatasetName(request.getDatasetName().trim());
        dataset.setDataType(request.getDataType());
        dataset.setDescription(request.getDescription());
        dataset.setStorageType(isBlank(request.getStorageType())
                ? ("TEXT".equals(request.getDataType()) ? "TEXT" : "FILE") : request.getStorageType());
        dataset.setStatus(isBlank(request.getStatus()) ? "ENABLED" : request.getStatus());
        dataset.setOwnerId(RequestContext.currentOperator());
        dataset.setOwnerName(RequestContext.currentOperatorName());
        dataset.setCreateBy(RequestContext.currentOperator());
        dataset.setRemark(request.getRemark());
        datasetDao.insert(dataset);

        logService.record("DATASET", "CREATE", "DATASET", dataset.getId(), dataset.getDatasetName());
        return datasetDao.selectById(dataset.getId());
    }

    @Transactional(rollbackFor = Exception.class)
    public void update(Long id, DatasetRequest request) {
        AnDataset exists = detail(id);
        AnDataset dataset = new AnDataset();
        dataset.setId(id);
        dataset.setDatasetName(isBlank(request.getDatasetName())
                ? exists.getDatasetName() : request.getDatasetName().trim());
        dataset.setDataType(isBlank(request.getDataType()) ? exists.getDataType() : request.getDataType());
        dataset.setDescription(request.getDescription() == null ? exists.getDescription() : request.getDescription());
        dataset.setStorageType(isBlank(request.getStorageType())
                ? exists.getStorageType() : request.getStorageType());
        dataset.setStatus(isBlank(request.getStatus()) ? exists.getStatus() : request.getStatus());
        dataset.setRemark(request.getRemark() == null ? exists.getRemark() : request.getRemark());

        if (datasetDao.countTaskRefs(id) > 0 && !dataset.getDataType().equals(exists.getDataType())) {
            throw new BizException("该数据集已被任务引用，不能修改数据类型");
        }
        datasetDao.update(dataset);
        logService.record("DATASET", "UPDATE", "DATASET", id, dataset.getDatasetName());
    }

    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        AnDataset dataset = detail(id);
        if (datasetDao.countTaskRefs(id) > 0) {
            throw new BizException("该数据集已被任务引用，不能删除；请改为停用");
        }
        datasetDao.deleteItemsByDataset(id);
        datasetDao.deleteById(id);
        logService.record("DATASET", "DELETE", "DATASET", id, dataset.getDatasetName());
    }

    public PageResult<AnDatasetItem> items(Long datasetId, String keyword, Integer pageNum, Integer pageSize) {
        detail(datasetId);
        int num = PageParam.pageNum(pageNum);
        int size = PageParam.pageSize(pageSize);
        List<AnDatasetItem> rows = datasetDao.selectItemsPage(datasetId, keyword,
                PageParam.offset(num, size), size);
        return new PageResult<AnDatasetItem>(rows, datasetDao.selectItemsCount(datasetId, keyword), num, size);
    }

    public List<AnDatasetItem> allItems(Long datasetId) {
        detail(datasetId);
        return datasetDao.selectItemsByDataset(datasetId);
    }

    public List<AnDatasetItem> itemsByIds(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return new ArrayList<AnDatasetItem>();
        }
        return datasetDao.selectItemsByIds(ids);
    }

    /** 文本型样本批量录入（每行一条，空行忽略）。 */
    @Transactional(rollbackFor = Exception.class)
    public int addTextItems(Long datasetId, List<String> contents) {
        AnDataset dataset = detail(datasetId);
        if (!"TEXT".equals(dataset.getDataType())) {
            throw new BizException("仅文本数据集支持批量文本录入");
        }
        if (contents == null || contents.isEmpty()) {
            throw new BizException("请至少提供一条文本样本");
        }
        int nextNo = nextItemNo(datasetId);
        int added = 0;
        for (String content : contents) {
            if (content == null || content.trim().isEmpty()) {
                continue;
            }
            AnDatasetItem item = new AnDatasetItem();
            item.setDatasetId(datasetId);
            item.setItemNo(nextNo++);
            item.setItemKey("TXT-" + item.getItemNo());
            item.setContent(content.trim());
            item.setStatus("READY");
            datasetDao.insertItem(item);
            added++;
        }
        if (added == 0) {
            throw new BizException("没有有效文本内容");
        }
        datasetDao.refreshItemTotal(datasetId);
        datasetDao.bumpVersion(datasetId);
        logService.record("DATASET", "ADD_TEXT", "DATASET", datasetId, "新增文本样本 " + added + " 条");
        return added;
    }

    /** 文件型样本上传（图片/音频/视频），一次可多选。 */
    @Transactional(rollbackFor = Exception.class)
    public int uploadItems(Long datasetId, MultipartFile[] files) {
        AnDataset dataset = detail(datasetId);
        if ("TEXT".equals(dataset.getDataType())) {
            throw new BizException("文本数据集请使用「批量文本录入」");
        }
        if (files == null || files.length == 0) {
            throw new BizException("请选择要上传的文件");
        }
        int nextNo = nextItemNo(datasetId);
        int added = 0;
        for (MultipartFile file : files) {
            if (file == null || file.isEmpty()) {
                continue;
            }
            String mime = file.getContentType() == null ? "" : file.getContentType();
            checkMime(dataset.getDataType(), mime, file.getOriginalFilename());

            Map<String, Object> stored = fileStorageService.save(file);
            AnDatasetItem item = new AnDatasetItem();
            item.setDatasetId(datasetId);
            item.setItemNo(nextNo++);
            item.setItemKey("FILE-" + item.getItemNo());
            item.setFileName((String) stored.get("name"));
            item.setFilePath((String) stored.get("path"));
            item.setFileUrl((String) stored.get("url"));
            item.setMimeType(mime);
            item.setFileSize((Long) stored.get("size"));
            item.setWidth((Integer) stored.get("width"));
            item.setHeight((Integer) stored.get("height"));
            if ("IMAGE".equals(dataset.getDataType())) {
                Map<String, Object> preview = imagePreviewService.generate((File) stored.get("file"));
                if (preview != null) {
                    item.setFileUrl((String) preview.get("url"));
                    item.setWidth((Integer) preview.get("width"));
                    item.setHeight((Integer) preview.get("height"));
                }
            }
            item.setStatus("READY");
            datasetDao.insertItem(item);
            added++;
        }
        if (added == 0) {
            throw new BizException("没有可用的上传文件");
        }
        datasetDao.refreshItemTotal(datasetId);
        datasetDao.bumpVersion(datasetId);
        logService.record("DATASET", "UPLOAD", "DATASET", datasetId, "上传样本 " + added + " 个");
        return added;
    }

    @Transactional(rollbackFor = Exception.class)
    public void deleteItem(Long itemId) {
        AnDatasetItem item = datasetDao.selectItemById(itemId);
        if (item == null) {
            throw new BizException("样本不存在或已删除");
        }
        if (datasetDao.countItemRefs(itemId) > 0) {
            throw new BizException("该样本已被任务引用，不能删除");
        }
        datasetDao.deleteItem(itemId);
        datasetDao.refreshItemTotal(item.getDatasetId());
        datasetDao.bumpVersion(item.getDatasetId());
    }

    // ---------------------------------------------------------------

    private int nextItemNo(Long datasetId) {
        Integer max = datasetDao.selectMaxItemNo(datasetId);
        return (max == null ? 0 : max) + 1;
    }

    private void checkMime(String dataType, String mime, String fileName) {
        String lower = fileName == null ? "" : fileName.toLowerCase();
        boolean ok;
        if ("IMAGE".equals(dataType)) {
            ok = mime.startsWith("image/") || lower.endsWith(".jpg") || lower.endsWith(".jpeg")
                    || lower.endsWith(".png") || lower.endsWith(".svg") || lower.endsWith(".webp")
                    || lower.endsWith(".tif") || lower.endsWith(".tiff") || lower.endsWith(".bmp");
        } else if ("AUDIO".equals(dataType)) {
            ok = mime.startsWith("audio/") || lower.endsWith(".mp3") || lower.endsWith(".wav")
                    || lower.endsWith(".m4a") || lower.endsWith(".ogg");
        } else if ("VIDEO".equals(dataType)) {
            ok = mime.startsWith("video/") || lower.endsWith(".mp4") || lower.endsWith(".webm")
                    || lower.endsWith(".mov");
        } else if ("DOC".equals(dataType)) {
            ok = lower.endsWith(".xlsx") || lower.endsWith(".xls") || lower.endsWith(".pdf");
        } else {
            ok = true;
        }
        if (!ok) {
            throw new BizException("文件类型与数据集不匹配：" + fileName + "（" + mime + "）");
        }
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}
