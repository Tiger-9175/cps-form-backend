package avicit.form.annotation.service;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.baomidou.dynamic.datasource.annotation.DS;

import avicit.form.annotation.common.BizException;
import avicit.form.annotation.common.PageParam;
import avicit.form.annotation.common.PageResult;
import avicit.form.annotation.common.RequestContext;
import avicit.form.annotation.dao.ReleaseDao;
import avicit.form.annotation.dto.ReleaseItemDetail;
import avicit.form.annotation.dto.ReleaseResultDetail;
import avicit.form.annotation.entity.AnDatasetRelease;
import avicit.form.annotation.entity.AnEvalCase;
import avicit.form.annotation.entity.AnExportJob;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.security.MessageDigest;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 发布物导出服务：把 Release 输出为下游可直接加载的格式。
 *
 * <p>P0 支持 MANIFEST / JSONL / RAG；COCO/YOLO/SFT 在 A 线与微调场景接入。</p>
 */
@DS("lcqd")
@Service("anexportService")
public class ExportService {

    @Value("${annotation.file-dir:./data/annotation-files}")
    private String fileDir;

    @Autowired
    private ReleaseDao releaseDao;

    @Autowired
    private LogService logService;

    public AnExportJob job(Long id) {
        AnExportJob job = releaseDao.selectExportById(id);
        if (job == null) {
            throw new BizException("导出任务不存在");
        }
        return job;
    }

    public PageResult<AnExportJob> page(Long releaseId, Integer pageNum, Integer pageSize) {
        int num = PageParam.pageNum(pageNum);
        int size = PageParam.pageSize(pageSize);
        List<AnExportJob> rows = releaseDao.selectExportPage(releaseId,
                PageParam.offset(num, size), size);
        return new PageResult<AnExportJob>(rows, releaseDao.countExportPage(releaseId), num, size);
    }

    public AnExportJob export(Long releaseId, String format) {
        AnDatasetRelease release = releaseDao.selectById(releaseId);
        if (release == null) {
            throw new BizException("发布物不存在");
        }
        if (!"BUILT".equals(release.getStatus()) && !"RELEASED".equals(release.getStatus())) {
            throw new BizException("只有 BUILT 或 RELEASED 状态可以导出");
        }
        String fmt = format == null ? "MANIFEST" : format.trim().toUpperCase();
        String content;
        String ext;
        if ("MANIFEST".equals(fmt)) {
            if (isBlank(release.getManifestJson())) {
                throw new BizException("发布物尚未 build，暂无 manifest");
            }
            content = release.getManifestJson();
            ext = ".json";
        } else if ("COCO".equals(fmt)) {
            content = buildCoco(release);
            ext = ".json";
        } else if ("QA".equals(fmt) || "SFT".equals(fmt)) {
            content = buildQaJsonl(release, fmt);
            ext = ".jsonl";
        } else if ("JSONL".equals(fmt) || "RAG".equals(fmt)) {
            content = buildJsonl(release, fmt);
            ext = ".jsonl";
        } else {
            throw new BizException("P0 暂支持 MANIFEST / JSONL / RAG / COCO / QA / SFT；" + fmt + " 将在后续接入");
        }

        byte[] bytes = content.getBytes(StandardCharsets.UTF_8);
        String fileName = release.getReleaseCode() + "-" + fmt + "-"
                + new SimpleDateFormat("yyyyMMddHHmmss").format(new Date()) + ext;
        File dir = new File(new File(fileDir).getAbsoluteFile(), "exports");
        if (!dir.exists() && !dir.mkdirs()) {
            throw new BizException("导出目录不可写：" + dir.getAbsolutePath());
        }
        File dest = new File(dir, fileName);
        try {
            Files.write(dest.toPath(), bytes);
        } catch (Exception e) {
            throw new BizException("导出文件写入失败：" + e.getMessage(), e);
        }

        AnExportJob job = new AnExportJob();
        job.setReleaseId(releaseId);
        job.setFormat(fmt);
        job.setFilePath("exports/" + fileName);
        job.setFileSize((long) bytes.length);
        job.setChecksum(sha256(bytes));
        job.setStatus("DONE");
        job.setMessage("导出成功");
        job.setCreateBy(RequestContext.currentOperator());
        job.setFinishTime(new Date());
        releaseDao.insertExport(job);

        logService.record("EXPORT", "EXPORT", "RELEASE", releaseId,
                fmt + " / " + job.getFilePath() + " / " + job.getChecksum());
        return releaseDao.selectExportById(job.getId());
    }

    // ---------------------------------------------------------------

    /**
     * QA / SFT 导出：取发布物关联评测集的用例。
     * QA 输出 question/answer；SFT 输出 messages 数组。
     */
    private String buildQaJsonl(AnDatasetRelease release, String format) {
        List<AnEvalCase> cases = releaseDao.selectEvalCasesByRelease(release.getId());
        if (cases == null || cases.isEmpty()) {
            throw new BizException("发布物未关联评测集，或评测集没有用例");
        }
        StringBuilder sb = new StringBuilder();
        int count = 0;
        for (AnEvalCase evalCase : cases) {
            if (isBlank(evalCase.getQuestion()) || isBlank(evalCase.getGroundTruth())) {
                continue;
            }
            JSONObject metadata = new JSONObject();
            metadata.put("releaseCode", release.getReleaseCode());
            metadata.put("releaseType", release.getReleaseType());
            metadata.put("caseId", evalCase.getId());
            metadata.put("evalSetId", evalCase.getEvalSetId());
            metadata.put("tags", evalCase.getTags());
            metadata.put("difficulty", evalCase.getDifficulty());

            JSONObject line = new JSONObject();
            if ("SFT".equals(format)) {
                JSONArray messages = new JSONArray();
                JSONObject user = new JSONObject();
                user.put("role", "user");
                user.put("content", evalCase.getQuestion());
                JSONObject assistant = new JSONObject();
                assistant.put("role", "assistant");
                assistant.put("content", evalCase.getGroundTruth());
                messages.add(user);
                messages.add(assistant);
                line.put("messages", messages);
                line.put("metadata", metadata);
            } else {
                line.put("id", release.getReleaseCode() + "-" + evalCase.getId());
                line.put("question", evalCase.getQuestion());
                line.put("answer", evalCase.getGroundTruth());
                line.put("tags", evalCase.getTags());
                line.put("difficulty", evalCase.getDifficulty());
                line.put("metadata", metadata);
            }
            sb.append(line.toJSONString()).append('\n');
            count++;
        }
        if (count == 0) {
            throw new BizException("评测用例缺少问题或标准答案，无法导出");
        }
        return sb.toString();
    }

    private String buildJsonl(AnDatasetRelease release, String format) {
        if ("RAG".equals(format) && "KNOWLEDGE".equals(release.getReleaseType())) {
            String chunks = buildRagChunks(release);
            if (chunks != null && chunks.length() > 0) {
                return chunks;
            }
        }
        List<ReleaseItemDetail> items = releaseDao.selectItemDetails(release.getId());

        StringBuilder sb = new StringBuilder();
        for (ReleaseItemDetail item : items) {
            String split = item.getSplit();
            String hash = item.getContentHash();

            JSONObject line = new JSONObject();
            JSONObject metadata = new JSONObject();
            metadata.put("releaseCode", release.getReleaseCode());
            metadata.put("releaseType", release.getReleaseType());
            metadata.put("datasetVersion", release.getDatasetVersion());
            metadata.put("itemId", item.getDatasetItemId());
            metadata.put("itemKey", item.getItemKey());
            metadata.put("split", split);
            metadata.put("hash", hash);
            metadata.put("source", item.getFileName());
            metadata.put("fileUrl", item.getFileUrl());

            if ("RAG".equals(format)) {
                line.put("id", release.getReleaseCode() + "-" + item.getDatasetItemId());
                line.put("text", ragText(item));
                line.put("metadata", metadata);
            } else {
                line.put("id", item.getDatasetItemId());
                line.put("itemNo", item.getItemNo());
                line.put("itemKey", item.getItemKey());
                line.put("split", split);
                line.put("hash", hash);
                line.put("content", item.getContent());
                line.put("fileUrl", item.getFileUrl());
                line.put("fileName", item.getFileName());
                line.put("meta", item.getMetaJson());
            }
            sb.append(line.toJSONString()).append('\n');
        }
        return sb.toString();
    }

    /**
     * KNOWLEDGE 发布：优先用 FORM 标注结果按 chunkTemplate 生成字段级知识块。
     * 没有标注结果时回退到原始文本/文件 URL。
     */
    private String buildRagChunks(AnDatasetRelease release) {
        List<ReleaseResultDetail> results = releaseDao.selectFormResults(release.getId());
        if (results == null || results.isEmpty()) {
            return null;
        }
        JSONObject schema = parseJsonObject(release.getSchemaSnapshot());
        JSONArray fields = schema == null ? null : schema.getJSONArray("fields");
        if (fields == null || fields.isEmpty()) {
            return null;
        }
        StringBuilder sb = new StringBuilder();
        Set<Long> seen = new LinkedHashSet<Long>();
        for (ReleaseResultDetail result : results) {
            if (result.getDatasetItemId() == null || !seen.add(result.getDatasetItemId())) {
                continue;
            }
            JSONObject res = parseJsonObject(result.getResultJson());
            JSONObject values = res == null ? null : res.getJSONObject("fields");
            if (values == null || values.isEmpty()) {
                continue;
            }
            for (int i = 0; i < fields.size(); i++) {
                JSONObject field = fields.getJSONObject(i);
                String code = field.getString("code");
                if (isBlank(code)) {
                    code = field.getString("key");
                }
                String template = field.getString("chunkTemplate");
                if (isBlank(code) || isBlank(template)) {
                    continue;
                }
                String value = valueText(values.get(code));
                if (isBlank(value)) {
                    continue;
                }
                String text = template.replace("{value}", value);
                if (text.length() > 4000) {
                    text = text.substring(0, 4000);
                }
                JSONObject metadata = new JSONObject();
                metadata.put("releaseCode", release.getReleaseCode());
                metadata.put("releaseType", release.getReleaseType());
                metadata.put("datasetVersion", release.getDatasetVersion());
                metadata.put("itemId", result.getDatasetItemId());
                metadata.put("fieldCode", code);
                metadata.put("fieldName", field.getString("name"));
                metadata.put("source", "FORM");

                JSONObject line = new JSONObject();
                line.put("id", release.getReleaseCode() + "-" + result.getDatasetItemId() + "-" + code);
                line.put("text", text);
                line.put("metadata", metadata);
                sb.append(line.toJSONString()).append('\n');
            }
        }
        return sb.toString();
    }

    /**
     * TRAINING 发布：把 BBOX / SEG 结果转为 COCO。
     * 归一化坐标按图片宽高还原为像素；类别 id 使用 labelMap.modelId + 1。
     */
    private String buildCoco(AnDatasetRelease release) {
        List<ReleaseItemDetail> items = releaseDao.selectItemDetails(release.getId());
        Map<Long, ReleaseItemDetail> itemMap = new HashMap<Long, ReleaseItemDetail>();
        JSONArray images = new JSONArray();
        for (ReleaseItemDetail item : items) {
            JSONObject image = new JSONObject();
            image.put("id", item.getDatasetItemId());
            image.put("file_name", imageName(item));
            image.put("width", item.getWidth() == null ? 1 : item.getWidth());
            image.put("height", item.getHeight() == null ? 1 : item.getHeight());
            images.add(image);
            itemMap.put(item.getDatasetItemId(), item);
        }

        JSONArray categories = new JSONArray();
        Map<String, Integer> categoryIds = new HashMap<String, Integer>();
        JSONArray labelMap = parseJsonArray(release.getLabelMap());
        if (labelMap != null) {
            for (int i = 0; i < labelMap.size(); i++) {
                JSONObject label = labelMap.getJSONObject(i);
                String key = label.getString("key");
                if (isBlank(key)) {
                    continue;
                }
                Integer modelId = label.getInteger("modelId");
                int categoryId = (modelId == null ? i : modelId) + 1;
                categoryIds.put(key, categoryId);
                JSONObject category = new JSONObject();
                category.put("id", categoryId);
                category.put("name", label.getString("name"));
                category.put("key", key);
                categories.add(category);
            }
        }

        JSONArray annotations = new JSONArray();
        List<ReleaseResultDetail> results = releaseDao.selectDrawingResults(release.getId());
        Set<Long> seen = new LinkedHashSet<Long>();
        int annotationId = 1;
        for (ReleaseResultDetail result : results) {
            if (result.getDatasetItemId() == null || !seen.add(result.getDatasetItemId())) {
                continue;
            }
            ReleaseItemDetail item = itemMap.get(result.getDatasetItemId());
            if (item == null) {
                continue;
            }
            JSONObject res = parseJsonObject(result.getResultJson());
            if (res == null) {
                continue;
            }
            double width = item.getWidth() == null || item.getWidth() <= 0 ? 1 : item.getWidth();
            double height = item.getHeight() == null || item.getHeight() <= 0 ? 1 : item.getHeight();

            if ("BBOX".equals(result.getTaskType())) {
                JSONArray boxes = res.getJSONArray("boxes");
                if (boxes == null) {
                    continue;
                }
                for (int i = 0; i < boxes.size(); i++) {
                    JSONObject box = boxes.getJSONObject(i);
                    Integer categoryId = categoryIds.get(box.getString("label"));
                    if (categoryId == null) {
                        continue;
                    }
                    double x = clamp(box.getDoubleValue("x")) * width;
                    double y = clamp(box.getDoubleValue("y")) * height;
                    double w = clamp(box.getDoubleValue("w")) * width;
                    double h = clamp(box.getDoubleValue("h")) * height;
                    JSONArray bbox = new JSONArray();
                    bbox.add(x);
                    bbox.add(y);
                    bbox.add(w);
                    bbox.add(h);

                    JSONObject ann = new JSONObject();
                    ann.put("id", annotationId++);
                    ann.put("image_id", item.getDatasetItemId());
                    ann.put("category_id", categoryId);
                    ann.put("bbox", bbox);
                    ann.put("area", w * h);
                    ann.put("iscrowd", 0);
                    annotations.add(ann);
                }
            } else if ("SEG".equals(result.getTaskType())) {
                JSONArray shapes = res.getJSONArray("shapes");
                if (shapes == null) {
                    continue;
                }
                for (int i = 0; i < shapes.size(); i++) {
                    JSONObject shape = shapes.getJSONObject(i);
                    Integer categoryId = categoryIds.get(shape.getString("label"));
                    JSONArray points = shape.getJSONArray("points");
                    if (categoryId == null || points == null || points.size() < 3) {
                        continue;
                    }
                    JSONArray segmentation = new JSONArray();
                    double minX = Double.MAX_VALUE, minY = Double.MAX_VALUE;
                    double maxX = -Double.MAX_VALUE, maxY = -Double.MAX_VALUE;
                    for (int p = 0; p < points.size(); p++) {
                        JSONArray point = points.getJSONArray(p);
                        double px = clamp(point.getDoubleValue(0)) * width;
                        double py = clamp(point.getDoubleValue(1)) * height;
                        segmentation.add(px);
                        segmentation.add(py);
                        minX = Math.min(minX, px);
                        minY = Math.min(minY, py);
                        maxX = Math.max(maxX, px);
                        maxY = Math.max(maxY, py);
                    }
                    JSONArray segmentationList = new JSONArray();
                    segmentationList.add(segmentation);
                    JSONArray bbox = new JSONArray();
                    bbox.add(minX);
                    bbox.add(minY);
                    bbox.add(maxX - minX);
                    bbox.add(maxY - minY);

                    JSONObject ann = new JSONObject();
                    ann.put("id", annotationId++);
                    ann.put("image_id", item.getDatasetItemId());
                    ann.put("category_id", categoryId);
                    ann.put("segmentation", segmentationList);
                    ann.put("bbox", bbox);
                    ann.put("area", polygonArea(segmentation));
                    ann.put("iscrowd", 0);
                    annotations.add(ann);
                }
            }
        }

        JSONObject info = new JSONObject();
        info.put("description", release.getReleaseName());
        info.put("version", release.getDatasetVersion());
        info.put("date_created", new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date()));
        info.put("release_code", release.getReleaseCode());

        JSONObject coco = new JSONObject();
        coco.put("info", info);
        coco.put("images", images);
        coco.put("annotations", annotations);
        coco.put("categories", categories);
        return coco.toJSONString();
    }

    private String imageName(ReleaseItemDetail item) {
        if (!isBlank(item.getFileName())) {
            return item.getFileName();
        }
        if (!isBlank(item.getItemKey())) {
            return item.getItemKey();
        }
        return item.getDatasetItemId() + ".jpg";
    }

    private JSONArray parseJsonArray(String json) {
        if (isBlank(json)) {
            return null;
        }
        try {
            return JSON.parseArray(json);
        } catch (Exception e) {
            return null;
        }
    }

    private double clamp(double value) {
        return Math.max(0, Math.min(1, value));
    }

    private double polygonArea(JSONArray flat) {
        double area = 0;
        int n = flat.size() / 2;
        for (int i = 0; i < n; i++) {
            double x1 = flat.getDoubleValue(i * 2);
            double y1 = flat.getDoubleValue(i * 2 + 1);
            double x2 = flat.getDoubleValue(((i + 1) % n) * 2);
            double y2 = flat.getDoubleValue(((i + 1) % n) * 2 + 1);
            area += x1 * y2 - x2 * y1;
        }
        return Math.abs(area) / 2;
    }

    private JSONObject parseJsonObject(String json) {
        if (isBlank(json)) {
            return null;
        }
        try {
            return JSON.parseObject(json);
        } catch (Exception e) {
            return null;
        }
    }

    private String valueText(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof JSONArray) {
            JSONArray array = (JSONArray) value;
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < array.size(); i++) {
                if (sb.length() > 0) {
                    sb.append("、");
                }
                sb.append(array.getString(i));
            }
            return sb.toString();
        }
        if (value instanceof List) {
            List<?> list = (List<?>) value;
            StringBuilder sb = new StringBuilder();
            for (Object item : list) {
                if (sb.length() > 0) {
                    sb.append("、");
                }
                sb.append(item == null ? "" : String.valueOf(item));
            }
            return sb.toString();
        }
        return String.valueOf(value);
    }

    private String ragText(ReleaseItemDetail item) {
        if (!isBlank(item.getContent())) {
            return item.getContent();
        }
        StringBuilder sb = new StringBuilder();
        if (!isBlank(item.getFileName())) {
            sb.append(item.getFileName());
        }
        if (!isBlank(item.getFileUrl())) {
            if (sb.length() > 0) {
                sb.append(" | ");
            }
            sb.append(item.getFileUrl());
        }
        return sb.toString();
    }

    private String sha256(byte[] bytes) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] out = digest.digest(bytes);
            StringBuilder sb = new StringBuilder();
            for (byte b : out) {
                sb.append(String.format("%02x", b & 0xff));
            }
            return sb.toString();
        } catch (Exception e) {
            throw new BizException("计算导出文件 checksum 失败：" + e.getMessage(), e);
        }
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}
