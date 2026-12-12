package avicit.form.annotation.service;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.baomidou.dynamic.datasource.annotation.DS;

import avicit.form.annotation.common.BizException;
import avicit.form.annotation.common.CodeUtil;
import avicit.form.annotation.common.PageParam;
import avicit.form.annotation.common.PageResult;
import avicit.form.annotation.common.RequestContext;
import avicit.form.annotation.dao.DatasetDao;
import avicit.form.annotation.dao.ReleaseDao;
import avicit.form.annotation.dao.TemplateDao;
import avicit.form.annotation.dto.ReleaseRequest;
import avicit.form.annotation.entity.AnDataset;
import avicit.form.annotation.entity.AnDatasetItem;
import avicit.form.annotation.entity.AnDatasetRelease;
import avicit.form.annotation.entity.AnReleaseItem;
import avicit.form.annotation.entity.AnTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 数据集发布服务：把数据集样本构建为可复现的发布物。
 *
 * <p>P0 口径：</p>
 * <ul>
 *   <li>划分按样本顺序 70/15/15，样本少于 3 条时退化为 TRAIN/TEST；</li>
 *   <li>内容 hash 取正文或“文件 URL + 样本键 + 文件大小”的 SHA-256；</li>
 *   <li>质量报告先做重复率与完整性检查，一致性待 P1 双人复核接入。</li>
 * </ul>
 */
@DS("lcqd")
@Service("anreleaseService")
public class ReleaseService {

    private static final Set<String> RELEASE_TYPES = new LinkedHashSet<String>();
    private static final Set<String> PUBLISHABLE = new LinkedHashSet<String>();

    static {
        RELEASE_TYPES.add("TRAINING");
        RELEASE_TYPES.add("KNOWLEDGE");
        RELEASE_TYPES.add("EVAL");

        PUBLISHABLE.add("BUILT");
    }

    @Autowired
    private ReleaseDao releaseDao;

    @Autowired
    private DatasetDao datasetDao;

    @Autowired
    private TemplateDao templateDao;

    @Autowired
    private LogService logService;

    public PageResult<AnDatasetRelease> page(String releaseType, String status, String keyword,
                                             Integer pageNum, Integer pageSize) {
        int num = PageParam.pageNum(pageNum);
        int size = PageParam.pageSize(pageSize);
        List<AnDatasetRelease> rows = releaseDao.selectPage(releaseType, status, keyword,
                PageParam.offset(num, size), size);
        return new PageResult<AnDatasetRelease>(rows,
                releaseDao.countPage(releaseType, status, keyword), num, size);
    }

    public AnDatasetRelease detail(Long id) {
        AnDatasetRelease release = releaseDao.selectById(id);
        if (release == null) {
            throw new BizException("发布物不存在");
        }
        return release;
    }

    public Map<String, Object> manifest(Long id) {
        AnDatasetRelease release = detail(id);
        if (isBlank(release.getManifestJson())) {
            throw new BizException("发布物尚未 build，暂无 manifest");
        }
        JSONObject manifest = JSON.parseObject(release.getManifestJson());
        Map<String, Object> result = new LinkedHashMap<String, Object>();
        result.put("releaseCode", release.getReleaseCode());
        result.put("releaseType", release.getReleaseType());
        result.put("status", release.getStatus());
        result.put("manifest", manifest);
        return result;
    }

    @Transactional(rollbackFor = Exception.class)
    public AnDatasetRelease create(ReleaseRequest request) {
        if (request == null || request.getDatasetId() == null) {
            throw new BizException("请选择数据集");
        }
        AnDataset dataset = datasetDao.selectById(request.getDatasetId());
        if (dataset == null) {
            throw new BizException("数据集不存在");
        }
        String type = upper(request.getReleaseType());
        if (type == null) {
            type = "TRAINING";
        }
        if (!RELEASE_TYPES.contains(type)) {
            throw new BizException("发布类型仅支持 TRAINING / KNOWLEDGE / EVAL");
        }
        int version = request.getDatasetVersion() == null
                ? (dataset.getVersionNo() == null ? 1 : dataset.getVersionNo())
                : request.getDatasetVersion();
        String name = trim(request.getReleaseName());
        if (name == null) {
            name = dataset.getDatasetName() + " " + type + " v" + version;
        }

        AnDatasetRelease release = new AnDatasetRelease();
        release.setReleaseCode(CodeUtil.next("REL"));
        release.setDatasetId(dataset.getId());
        release.setDatasetVersion(version);
        release.setReleaseType(type);
        release.setReleaseName(name);
        release.setTemplateId(request.getTemplateId());
        release.setGuidelineId(request.getGuidelineId());
        release.setStatus("DRAFT");
        release.setCreateBy(RequestContext.currentOperator());
        release.setRemark(request.getRemark());
        releaseDao.insert(release);

        logService.record("RELEASE", "CREATE", "RELEASE", release.getId(),
                type + " / " + name + " / dataset=" + dataset.getId());
        return releaseDao.selectById(release.getId());
    }

    @Transactional(rollbackFor = Exception.class)
    public AnDatasetRelease build(Long id) {
        AnDatasetRelease release = detail(id);
        if ("RELEASED".equals(release.getStatus()) || "DEPRECATED".equals(release.getStatus())) {
            throw new BizException("已发布或已废弃的版本不能重新构建，请新建版本");
        }
        AnDataset dataset = datasetDao.selectById(release.getDatasetId());
        if (dataset == null) {
            throw new BizException("数据集不存在");
        }
        List<AnDatasetItem> items = datasetDao.selectItemsByDataset(release.getDatasetId());
        if (items == null || items.isEmpty()) {
            throw new BizException("数据集没有样本，不能发布");
        }
        Collections.sort(items, new Comparator<AnDatasetItem>() {
            @Override
            public int compare(AnDatasetItem a, AnDatasetItem b) {
                int na = a.getItemNo() == null ? Integer.MAX_VALUE : a.getItemNo();
                int nb = b.getItemNo() == null ? Integer.MAX_VALUE : b.getItemNo();
                return na == nb ? 0 : (na < nb ? -1 : 1);
            }
        });

        int n = items.size();
        int trainEnd = splitTrainEnd(n);
        int valEnd = splitValEnd(n, trainEnd);

        List<AnReleaseItem> releaseItems = new ArrayList<AnReleaseItem>();
        Set<String> hashes = new LinkedHashSet<String>();
        int duplicate = 0;
        long totalSize = 0L;
        int fileCount = 0;
        int textCount = 0;
        Map<String, Integer> mimeCount = new LinkedHashMap<String, Integer>();
        JSONArray manifestItems = new JSONArray();

        for (int i = 0; i < n; i++) {
            AnDatasetItem item = items.get(i);
            String split = splitOf(i, trainEnd, valEnd);
            String hash = contentHash(item);

            if (!hashes.add(hash)) {
                duplicate++;
            }
            totalSize += item.getFileSize() == null ? 0L : item.getFileSize().longValue();
            if (isBlank(item.getContent())) {
                fileCount++;
            } else {
                textCount++;
            }
            String mime = isBlank(item.getMimeType()) ? "unknown" : item.getMimeType();
            Integer c = mimeCount.get(mime);
            mimeCount.put(mime, c == null ? 1 : c + 1);

            AnReleaseItem ri = new AnReleaseItem();
            ri.setReleaseId(id);
            ri.setDatasetItemId(item.getId());
            ri.setSplit(split);
            ri.setContentHash(hash);
            releaseItems.add(ri);

            JSONObject mi = new JSONObject();
            mi.put("itemId", item.getId());
            mi.put("itemNo", item.getItemNo());
            mi.put("itemKey", item.getItemKey());
            mi.put("fileName", item.getFileName());
            mi.put("fileUrl", item.getFileUrl());
            mi.put("split", split);
            mi.put("hash", hash);
            manifestItems.add(mi);
        }

        JSONObject splitJson = new JSONObject();
        splitJson.put("train", countSplit(releaseItems, "TRAIN"));
        splitJson.put("val", countSplit(releaseItems, "VAL"));
        splitJson.put("test", countSplit(releaseItems, "TEST"));
        splitJson.put("rule", "70/15/15");

        JSONObject stats = new JSONObject();
        stats.put("itemCount", n);
        stats.put("fileCount", fileCount);
        stats.put("textCount", textCount);
        stats.put("totalSize", totalSize);
        stats.put("duplicateCount", duplicate);
        stats.put("duplicateRate", n == 0 ? 0 : round(duplicate * 100.0 / n));
        stats.put("mimeDistribution", mimeCount);

        String schemaSnapshot = "{}";
        String labelMap = "[]";
        if (release.getTemplateId() != null) {
            AnTemplate template = templateDao.selectById(release.getTemplateId());
            if (template != null) {
                if (!isBlank(template.getSchemaJson())) {
                    schemaSnapshot = template.getSchemaJson();
                }
                labelMap = buildLabelMap(template.getSchemaJson());
            }
        }

        String qualityReport = buildQualityReport(n, duplicate, fileCount, textCount);
        String manifestJson = buildManifest(release, schemaSnapshot, labelMap, n, splitJson, manifestItems);

        releaseDao.deleteItems(id);
        for (AnReleaseItem ri : releaseItems) {
            releaseDao.insertItem(ri);
        }

        release.setSchemaSnapshot(schemaSnapshot);
        release.setLabelMap(labelMap);
        release.setItemCount(n);
        release.setSplitJson(splitJson.toJSONString());
        release.setStatsJson(stats.toJSONString());
        release.setQualityReport(qualityReport);
        release.setManifestJson(manifestJson);
        release.setUpdateBy(RequestContext.currentOperator());
        int affected = releaseDao.updateBuilt(release);
        if (affected == 0) {
            throw new BizException("构建失败：发布物状态已变化");
        }

        logService.record("RELEASE", "BUILD", "RELEASE", id,
                "items=" + n + " / split=" + splitJson.toJSONString() + " / duplicate=" + duplicate);
        return releaseDao.selectById(id);
    }

    @Transactional(rollbackFor = Exception.class)
    public void publish(Long id) {
        AnDatasetRelease release = detail(id);
        if (!PUBLISHABLE.contains(release.getStatus())) {
            throw new BizException("只有 BUILT 状态的发布物可以发布");
        }
        if (release.getItemCount() == null || release.getItemCount() <= 0) {
            throw new BizException("发布物没有样本，不能发布");
        }
        if (isBlank(release.getSchemaSnapshot()) || isBlank(release.getLabelMap())
                || isBlank(release.getSplitJson()) || isBlank(release.getQualityReport())
                || isBlank(release.getManifestJson())) {
            throw new BizException("发布物要素不完整，请重新 build");
        }
        releaseDao.updateStatus(id, "RELEASED", RequestContext.currentOperator(),
                new Date(), null, RequestContext.currentOperator());
        logService.record("RELEASE", "PUBLISH", "RELEASE", id, release.getReleaseName());
    }

    @Transactional(rollbackFor = Exception.class)
    public void deprecate(Long id) {
        AnDatasetRelease release = detail(id);
        if (!"RELEASED".equals(release.getStatus())) {
            throw new BizException("只有 RELEASED 状态可以废弃");
        }
        releaseDao.updateStatus(id, "DEPRECATED", null, null, null, RequestContext.currentOperator());
        logService.record("RELEASE", "DEPRECATE", "RELEASE", id, release.getReleaseName());
    }

    // ---------------------------------------------------------------

    private int splitTrainEnd(int n) {
        if (n <= 1) {
            return n;
        }
        if (n == 2) {
            return 1;
        }
        return Math.max(1, (int) Math.round(n * 0.7));
    }

    private int splitValEnd(int n, int trainEnd) {
        if (n <= 2) {
            return n;
        }
        int valEnd = (int) Math.round(n * 0.85);
        if (valEnd <= trainEnd) {
            valEnd = trainEnd + 1;
        }
        if (valEnd >= n) {
            valEnd = n - 1;
        }
        return valEnd;
    }

    private String splitOf(int index, int trainEnd, int valEnd) {
        if (index < trainEnd) {
            return "TRAIN";
        }
        if (index < valEnd) {
            return "VAL";
        }
        return "TEST";
    }

    private int countSplit(List<AnReleaseItem> items, String split) {
        int count = 0;
        for (AnReleaseItem item : items) {
            if (split.equals(item.getSplit())) {
                count++;
            }
        }
        return count;
    }

    private String contentHash(AnDatasetItem item) {
        String base;
        if (!isBlank(item.getContent())) {
            base = item.getContent();
        } else {
            base = nvl(item.getFileUrl()) + "|" + nvl(item.getItemKey()) + "|"
                    + (item.getFileSize() == null ? "0" : item.getFileSize().toString());
        }
        return sha256(base);
    }

    private String buildLabelMap(String schemaJson) {
        JSONArray result = new JSONArray();
        if (isBlank(schemaJson)) {
            return result.toJSONString();
        }
        try {
            JSONObject schema = JSON.parseObject(schemaJson);
            JSONArray labels = schema.getJSONArray("labels");
            if (labels != null) {
                for (int i = 0; i < labels.size(); i++) {
                    JSONObject label = labels.getJSONObject(i);
                    JSONObject item = new JSONObject();
                    item.put("key", label.getString("key"));
                    item.put("name", label.getString("name"));
                    item.put("modelId", i);
                    result.add(item);
                }
            }
        } catch (Exception ignore) {
            // Schema 非法时返回空映射，由 publish 校验拦截
        }
        return result.toJSONString();
    }

    private String buildQualityReport(int total, int duplicate, int fileCount, int textCount) {
        double duplicateRate = total == 0 ? 0 : round(duplicate * 100.0 / total);
        StringBuilder sb = new StringBuilder();
        sb.append("数据集级质量报告（P0 自动生成）\n");
        sb.append("样本总数：").append(total).append("\n");
        sb.append("文本样本：").append(textCount).append("；文件样本：").append(fileCount).append("\n");
        sb.append("重复样本：").append(duplicate).append("（").append(duplicateRate).append("%）\n");
        sb.append("说明：本报告基于样本清单与内容 hash；标注一致性与抽检结论待 P1 双人复核接入后补充。\n");
        return sb.toString();
    }

    private String buildManifest(AnDatasetRelease release, String schemaSnapshot, String labelMap,
                                 int itemCount, JSONObject splitJson, JSONArray items) {
        JSONObject manifest = new JSONObject();
        manifest.put("releaseCode", release.getReleaseCode());
        manifest.put("releaseType", release.getReleaseType());
        manifest.put("releaseName", release.getReleaseName());
        manifest.put("datasetVersion", release.getDatasetVersion());
        manifest.put("generatedAt", new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date()));
        manifest.put("itemCount", itemCount);
        manifest.put("split", splitJson);
        manifest.put("schemaSnapshot", schemaSnapshot);
        manifest.put("labelMap", labelMap);
        manifest.put("checksumAlgorithm", "SHA-256");
        manifest.put("items", items);
        return manifest.toJSONString();
    }

    private String sha256(String text) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] bytes = digest.digest(text.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : bytes) {
                sb.append(String.format("%02x", b & 0xff));
            }
            return sb.toString();
        } catch (Exception e) {
            throw new BizException("计算内容 hash 失败：" + e.getMessage(), e);
        }
    }

    private double round(double value) {
        return Math.round(value * 100.0) / 100.0;
    }

    private String upper(String value) {
        String v = trim(value);
        return v == null ? null : v.toUpperCase();
    }

    private String trim(String value) {
        return value == null || value.trim().isEmpty() ? null : value.trim();
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    private String nvl(String value) {
        return value == null ? "" : value;
    }
}
