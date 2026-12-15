package avicit.form.dataproduct.release.application;

import avicit.form.dataproduct.common.api.DpPageParam;
import avicit.form.dataproduct.common.api.DpPageResult;
import avicit.form.dataproduct.common.context.DpRequestContext;
import avicit.form.dataproduct.common.exception.DpBizException;
import avicit.form.dataproduct.common.util.DpCodeUtil;
import avicit.form.dataproduct.common.util.DpHashUtil;
import avicit.form.dataproduct.governance.dao.DpGovernanceDao;
import avicit.form.dataproduct.release.dao.DpReleaseDao;
import avicit.form.dataproduct.release.domain.DpEvalCase;
import avicit.form.dataproduct.release.domain.DpEvalRun;
import avicit.form.dataproduct.release.domain.DpEvalSet;
import avicit.form.dataproduct.release.domain.DpEvalTarget;
import avicit.form.dataproduct.release.domain.DpExportJob;
import avicit.form.dataproduct.release.domain.DpKbPackage;
import avicit.form.dataproduct.release.domain.DpRelease;
import avicit.form.dataproduct.release.domain.DpReleaseItem;
import avicit.form.dataproduct.release.domain.DpTrainingPackage;
import avicit.form.dataproduct.release.dto.DpEvalSetRequest;
import avicit.form.dataproduct.release.dto.DpEvalRunRequest;
import avicit.form.dataproduct.release.dto.DpPackageRequest;
import avicit.form.dataproduct.release.dto.DpReleaseItemView;
import avicit.form.dataproduct.release.dto.DpReleaseRequest;
import avicit.form.dataproduct.spec.dao.DpSpecDao;
import avicit.form.dataproduct.spec.domain.DpTemplate;
import avicit.form.dataproduct.work.dao.DpWorkDao;
import avicit.form.dataproduct.work.domain.DpTask;
import avicit.form.dataproduct.work.domain.DpWorkItem;
import com.baomidou.dynamic.datasource.annotation.DS;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.BufferedReader;
import java.io.File;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.math.BigDecimal;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.text.SimpleDateFormat;
import java.util.Arrays;
import java.util.Date;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 发布物构建 / 导出 / 评测集 / 知识包 / 训练包应用服务。
 *
 * <p>发布物是下游唯一消费入口：钉住数据集版本、模板、规范与每条提交。</p>
 */
@DS("lcqd")
@Service("dpReleaseService")
public class DpReleaseService {

    private static final Set<String> RELEASE_TYPES = new HashSet<String>(
            Arrays.asList("TRAINING", "KNOWLEDGE", "EVAL"));
    private static final Set<String> EVAL_TYPES = new HashSet<String>(
            Arrays.asList("CV", "RAG", "SFT"));
    private static final Set<String> TRAIN_FORMATS = new HashSet<String>(
            Arrays.asList("SFT", "DPO", "QA"));

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Value("${dataproduct.file-dir:./data/dp-files}")
    private String fileDir;

    @Autowired
    private DpReleaseDao releaseDao;

    @Autowired
    private DpWorkDao workDao;

    @Autowired
    private DpSpecDao specDao;

    @Autowired
    private DpGovernanceDao governanceDao;

    // ---------------------------------------------------------------
    // 发布物
    // ---------------------------------------------------------------

    public DpPageResult<DpRelease> page(String keyword, String releaseType, String status,
                                        Integer pageNum, Integer pageSize) {
        int num = DpPageParam.pageNum(pageNum);
        int size = DpPageParam.pageSize(pageSize);
        List<DpRelease> items = releaseDao.selectReleasePage(keyword, releaseType, status,
                DpPageParam.offset(num, size), size);
        long total = releaseDao.countRelease(keyword, releaseType, status);
        return DpPageResult.of(items, total, num, size);
    }

    public DpRelease detail(Long id) {
        return requireRelease(id);
    }

    /**
     * 从任务构建发布物：取质检通过/已验收且有提交记录的工作项。
     */
    @Transactional(rollbackFor = Exception.class)
    public DpRelease create(DpReleaseRequest request) {
        DpRequestContext.requireAdmin();
        if (request == null || isBlank(request.getReleaseName())) {
            throw new DpBizException("DP-400-080", "发布物名称不能为空");
        }
        if (isBlank(request.getReleaseType()) || !RELEASE_TYPES.contains(request.getReleaseType())) {
            throw new DpBizException("DP-400-081", "发布物类型仅支持 TRAINING/KNOWLEDGE/EVAL");
        }
        if (request.getTaskId() == null) {
            throw new DpBizException("DP-400-082", "请选择来源任务");
        }
        DpTask task = workDao.selectTaskById(request.getTaskId());
        if (task == null) {
            throw new DpBizException("DP-404-034", "任务不存在");
        }
        if (!"IN_PROGRESS".equals(task.getStatus()) && !"PUBLISHED".equals(task.getStatus())
                && !"COMPLETED".equals(task.getStatus())) {
            throw new DpBizException("DP-409-070", "任务尚未发布或已关闭，无法构建发布物");
        }
        List<DpWorkItem> workItems = workDao.selectReleasableWorkItems(task.getId());
        if (workItems == null || workItems.isEmpty()) {
            throw new DpBizException("DP-400-083", "任务下没有质检通过/已验收的提交");
        }
        // 双检/多槽同一样本只取一条：优先 ACCEPTED
        Map<Long, DpWorkItem> uniqueItems = new LinkedHashMap<Long, DpWorkItem>();
        for (DpWorkItem workItem : workItems) {
            DpWorkItem exists = uniqueItems.get(workItem.getItemId());
            if (exists == null
                    || ("ACCEPTED".equals(workItem.getStatus()) && !"ACCEPTED".equals(exists.getStatus()))) {
                uniqueItems.put(workItem.getItemId(), workItem);
            }
        }
        List<DpWorkItem> distinctItems = new java.util.ArrayList<DpWorkItem>(uniqueItems.values());

        String code = isBlank(request.getReleaseCode())
                ? DpCodeUtil.next("REL") : request.getReleaseCode().trim();
        if (releaseDao.countReleaseCode(code) > 0) {
            throw new DpBizException("DP-409-071", "发布物编码已存在：" + code);
        }

        DpRelease release = new DpRelease();
        release.setReleaseCode(code);
        release.setReleaseName(request.getReleaseName().trim());
        release.setReleaseType(request.getReleaseType());
        release.setDatasetId(task.getDatasetId());
        release.setDatasetVersionId(task.getDatasetVersionId());
        release.setTemplateId(task.getTemplateId());
        release.setGuidelineId(task.getGuidelineId());
        release.setSplitJson(request.getSplitJson());
        release.setStatus("DRAFT");
        release.setCreateBy(DpRequestContext.currentUserId());
        if (task.getTemplateId() != null) {
            DpTemplate template = specDao.selectTemplateById(task.getTemplateId());
            if (template != null) {
                release.setSchemaSnapshot(template.getSchemaJson());
            }
        }
        releaseDao.insertRelease(release);

        Map<String, Integer> splitCounts = new LinkedHashMap<String, Integer>();
        StringBuilder hashes = new StringBuilder();
        int itemNo = 1;
        for (DpWorkItem workItem : distinctItems) {
            DpReleaseItem item = new DpReleaseItem();
            item.setReleaseId(release.getId());
            item.setItemId(workItem.getItemId());
            item.setItemVersionId(workItem.getItemVersionId());
            item.setSubmissionId(workItem.getCurrentSubmissionId());
            item.setItemNo(itemNo);
            item.setSplit(assignSplit(request.getSplitJson(), itemNo - 1, distinctItems.size()));
            item.setQcStatus(workItem.getStatus());
            item.setContentHash(workItem.getResultHash());
            releaseDao.insertReleaseItem(item);
            if (item.getSplit() != null) {
                Integer count = splitCounts.get(item.getSplit());
                splitCounts.put(item.getSplit(), count == null ? 1 : count + 1);
            }
            if (workItem.getResultHash() != null) {
                hashes.append(workItem.getResultHash()).append('\n');
            }
            itemNo++;
        }

        Map<String, Object> manifest = new LinkedHashMap<String, Object>();
        manifest.put("releaseType", release.getReleaseType());
        manifest.put("itemCount", distinctItems.size());
        manifest.put("splits", splitCounts);
        String manifestJson = toJson(manifest);
        releaseDao.updateReleaseBuild(release.getId(), distinctItems.size(),
                DpHashUtil.sha256(hashes.toString()), manifestJson);
        governanceDao.insertLineage("TASK", String.valueOf(task.getId()),
                "RELEASE", String.valueOf(release.getId()), "PRODUCES");
        governanceDao.insertLineage("DATASET_VERSION", String.valueOf(task.getDatasetVersionId()),
                "RELEASE", String.valueOf(release.getId()), "SNAPSHOT");
        audit("BUILD", release.getId(), release.getReleaseName());
        return releaseDao.selectReleaseById(release.getId());
    }

    @Transactional(rollbackFor = Exception.class)
    public DpRelease publish(Long id) {
        DpRequestContext.requireAdmin();
        DpRelease release = requireRelease(id);
        if (!"BUILT".equals(release.getStatus()) && !"DRAFT".equals(release.getStatus())) {
            throw new DpBizException("DP-409-072", "只有构建完成/草稿的发布物可以发布");
        }
        if (release.getItemCount() == null || release.getItemCount() <= 0) {
            throw new DpBizException("DP-400-084", "发布物没有条目，不能发布");
        }
        releaseDao.publishRelease(id, DpRequestContext.currentUserId());
        audit("PUBLISH", id, release.getReleaseName());
        return releaseDao.selectReleaseById(id);
    }

    @Transactional(rollbackFor = Exception.class)
    public DpRelease deprecate(Long id) {
        DpRequestContext.requireAdmin();
        DpRelease release = requireRelease(id);
        if (!"PUBLISHED".equals(release.getStatus())) {
            throw new DpBizException("DP-409-073", "只有已发布的发布物可以废弃");
        }
        releaseDao.deprecateRelease(id, DpRequestContext.currentUserId());
        return releaseDao.selectReleaseById(id);
    }

    public DpPageResult<DpReleaseItemView> items(Long releaseId, String split,
                                                 Integer pageNum, Integer pageSize) {
        requireRelease(releaseId);
        int num = DpPageParam.pageNum(pageNum);
        int size = DpPageParam.pageSize(pageSize);
        List<DpReleaseItemView> items = releaseDao.selectReleaseItemsPage(releaseId, split,
                DpPageParam.offset(num, size), size);
        long total = releaseDao.countReleaseItems(releaseId, split);
        return DpPageResult.of(items, total, num, size);
    }

    public List<DpExportJob> exports(Long releaseId) {
        requireRelease(releaseId);
        return releaseDao.selectExportJobs(releaseId);
    }

    /**
     * 导出发布物为 JSONL（含样本内容、标注结果、split），文件落在 dp-files/exports。
     */
    @Transactional(rollbackFor = Exception.class)
    public DpExportJob export(Long releaseId, String format) {
        DpRequestContext.requireAdmin();
        DpRelease release = requireRelease(releaseId);
        if (!"PUBLISHED".equals(release.getStatus())) {
            throw new DpBizException("DP-409-074", "只有已发布的发布物可以导出");
        }
        String fmt = isBlank(format) ? "JSONL" : format.trim().toUpperCase();
        List<DpReleaseItemView> items = releaseDao.selectReleaseItemsAll(releaseId);
        if (items.isEmpty()) {
            throw new DpBizException("DP-400-085", "发布物没有可导出的条目");
        }
        StringBuilder content = new StringBuilder();
        long tokens = 0;
        for (DpReleaseItemView item : items) {
            Map<String, Object> row = new LinkedHashMap<String, Object>();
            row.put("itemNo", item.getItemNo());
            row.put("itemKey", item.getItemKey());
            row.put("split", item.getSplit());
            if (item.getContent() != null) {
                row.put("content", item.getContent());
            }
            if (item.getFileUrl() != null) {
                row.put("fileUrl", item.getFileUrl());
            }
            row.put("result", item.getResultJson());
            content.append(toJson(row)).append('\n');
            String text = (item.getContent() == null ? "" : item.getContent())
                    + (item.getResultJson() == null ? "" : item.getResultJson());
            tokens += Math.max(1, text.length() / 4);
        }
        String text = content.toString();
        String path = writeExportFile(release.getReleaseCode(), fmt, text);

        DpExportJob job = new DpExportJob();
        job.setReleaseId(releaseId);
        job.setFormat(fmt);
        job.setFilePath(path);
        job.setFileSize((long) text.getBytes(StandardCharsets.UTF_8).length);
        job.setChecksum(DpHashUtil.sha256(text));
        job.setTokenEstimate(tokens);
        job.setSampleCount((long) items.size());
        job.setStatus("SUCCESS");
        job.setMessage("导出 " + items.size() + " 条");
        job.setCreateBy(DpRequestContext.currentUserId());
        releaseDao.insertExportJob(job);
        return job;
    }

    // ---------------------------------------------------------------
    // 评测集
    // ---------------------------------------------------------------

    public DpPageResult<DpEvalSet> evalPage(String keyword, String evalType, String status,
                                            Integer pageNum, Integer pageSize) {
        int num = DpPageParam.pageNum(pageNum);
        int size = DpPageParam.pageSize(pageSize);
        List<DpEvalSet> items = releaseDao.selectEvalSetPage(keyword, evalType, status,
                DpPageParam.offset(num, size), size);
        long total = releaseDao.countEvalSet(keyword, evalType, status);
        return DpPageResult.of(items, total, num, size);
    }

    public Map<String, Object> evalDetail(Long id) {
        DpEvalSet evalSet = requireEvalSet(id);
        Map<String, Object> result = new LinkedHashMap<String, Object>();
        result.put("evalSet", evalSet);
        result.put("cases", releaseDao.selectEvalCases(id));
        return result;
    }

    @Transactional(rollbackFor = Exception.class)
    public DpEvalSet createEvalSet(DpEvalSetRequest request) {
        DpRequestContext.requireAdmin();
        if (request == null || isBlank(request.getEvalName())) {
            throw new DpBizException("DP-400-090", "评测集名称不能为空");
        }
        if (request.getReleaseId() == null) {
            throw new DpBizException("DP-400-091", "请选择 EVAL 类型发布物");
        }
        DpRelease release = requireRelease(request.getReleaseId());
        if (!"EVAL".equals(release.getReleaseType())) {
            throw new DpBizException("DP-409-075", "只有 EVAL 类型发布物可以生成评测集");
        }
        if (!"PUBLISHED".equals(release.getStatus()) && !"BUILT".equals(release.getStatus())) {
            throw new DpBizException("DP-409-076", "发布物尚未构建完成");
        }
        String evalType = isBlank(request.getEvalType()) ? "CV" : request.getEvalType();
        if (!EVAL_TYPES.contains(evalType)) {
            throw new DpBizException("DP-400-092", "评测类型仅支持 CV/RAG/SFT");
        }
        String code = isBlank(request.getEvalCode())
                ? DpCodeUtil.next("EV") : request.getEvalCode().trim();
        if (releaseDao.countEvalCode(code) > 0) {
            throw new DpBizException("DP-409-077", "评测集编码已存在：" + code);
        }

        DpEvalSet evalSet = new DpEvalSet();
        evalSet.setReleaseId(release.getId());
        evalSet.setEvalCode(code);
        evalSet.setEvalName(request.getEvalName().trim());
        evalSet.setEvalType(evalType);
        evalSet.setMetricJson(request.getMetricJson());
        evalSet.setStatus("DRAFT");
        evalSet.setCreateBy(DpRequestContext.currentUserId());
        evalSet.setRemark(request.getRemark());
        releaseDao.insertEvalSet(evalSet);

        List<DpReleaseItemView> items = releaseDao.selectReleaseItemsAll(release.getId());
        if (items.isEmpty()) {
            throw new DpBizException("DP-400-093", "发布物没有条目，无法生成评测用例");
        }
        for (DpReleaseItemView item : items) {
            DpEvalCase evalCase = new DpEvalCase();
            evalCase.setEvalSetId(evalSet.getId());
            evalCase.setCaseType("REGRESSION");
            evalCase.setDatasetItemId(item.getItemId());
            evalCase.setQuestion(isBlank(item.getContent()) ? item.getFileName() : item.getContent());
            evalCase.setGroundTruth(item.getResultJson());
            releaseDao.insertEvalCase(evalCase);
        }
        governanceDao.insertLineage("RELEASE", String.valueOf(release.getId()),
                "EVAL_SET", String.valueOf(evalSet.getId()), "GENERATES");
        audit("EVAL_SET", evalSet.getId(), evalSet.getEvalName());
        return releaseDao.selectEvalSetById(evalSet.getId());
    }

    @Transactional(rollbackFor = Exception.class)
    public DpEvalSet publishEvalSet(Long id) {
        DpRequestContext.requireAdmin();
        DpEvalSet evalSet = requireEvalSet(id);
        if (!"DRAFT".equals(evalSet.getStatus())) {
            throw new DpBizException("DP-409-078", "只有草稿评测集可以发布");
        }
        if (releaseDao.countEvalCases(id) <= 0) {
            throw new DpBizException("DP-400-094", "评测集没有用例");
        }
        releaseDao.updateEvalSetStatus(id, "PUBLISHED");
        return releaseDao.selectEvalSetById(id);
    }

    // ---------------------------------------------------------------
    // 知识包 / 训练包
    // ---------------------------------------------------------------

    public DpPageResult<DpKbPackage> kbPage(String keyword, Integer pageNum, Integer pageSize) {
        int num = DpPageParam.pageNum(pageNum);
        int size = DpPageParam.pageSize(pageSize);
        List<DpKbPackage> items = releaseDao.selectKbPackagePage(keyword,
                DpPageParam.offset(num, size), size);
        long total = releaseDao.countKbPackage(keyword);
        return DpPageResult.of(items, total, num, size);
    }

    @Transactional(rollbackFor = Exception.class)
    public DpKbPackage createKbPackage(DpPackageRequest request) {
        DpRequestContext.requireAdmin();
        if (request == null || request.getReleaseId() == null) {
            throw new DpBizException("DP-400-095", "请选择 KNOWLEDGE 类型发布物");
        }
        DpRelease release = requireRelease(request.getReleaseId());
        if (!"KNOWLEDGE".equals(release.getReleaseType())) {
            throw new DpBizException("DP-409-079", "只有 KNOWLEDGE 类型发布物可以生成知识包");
        }
        if (!"PUBLISHED".equals(release.getStatus())) {
            throw new DpBizException("DP-409-080", "请先发布发布物");
        }
        String code = isBlank(request.getPackageCode())
                ? DpCodeUtil.next("KB") : request.getPackageCode().trim();
        if (releaseDao.countKbCode(code) > 0) {
            throw new DpBizException("DP-409-081", "知识包编码已存在：" + code);
        }
        DpKbPackage pkg = new DpKbPackage();
        pkg.setReleaseId(release.getId());
        pkg.setPackageCode(code);
        pkg.setChunkCount(release.getItemCount());
        Map<String, Object> manifest = new LinkedHashMap<String, Object>();
        manifest.put("releaseCode", release.getReleaseCode());
        manifest.put("chunks", release.getItemCount());
        manifest.put("contentHash", release.getContentHash());
        pkg.setManifestJson(toJson(manifest));
        pkg.setStatus("READY");
        pkg.setCreateBy(DpRequestContext.currentUserId());
        releaseDao.insertKbPackage(pkg);
        governanceDao.insertLineage("RELEASE", String.valueOf(release.getId()),
                "KB_PACKAGE", String.valueOf(pkg.getId()), "GENERATES");
        audit("KB_PACKAGE", pkg.getId(), pkg.getPackageCode());
        return releaseDao.selectKbPackageById(pkg.getId());
    }

    public DpPageResult<DpTrainingPackage> trainingPage(String keyword,
                                                        Integer pageNum, Integer pageSize) {
        int num = DpPageParam.pageNum(pageNum);
        int size = DpPageParam.pageSize(pageSize);
        List<DpTrainingPackage> items = releaseDao.selectTrainingPackagePage(keyword,
                DpPageParam.offset(num, size), size);
        long total = releaseDao.countTrainingPackage(keyword);
        return DpPageResult.of(items, total, num, size);
    }

    @Transactional(rollbackFor = Exception.class)
    public DpTrainingPackage createTrainingPackage(DpPackageRequest request) {
        DpRequestContext.requireAdmin();
        if (request == null || request.getReleaseId() == null) {
            throw new DpBizException("DP-400-096", "请选择 TRAINING 类型发布物");
        }
        DpRelease release = requireRelease(request.getReleaseId());
        if (!"TRAINING".equals(release.getReleaseType())) {
            throw new DpBizException("DP-409-082", "只有 TRAINING 类型发布物可以生成训练包");
        }
        if (!"PUBLISHED".equals(release.getStatus())) {
            throw new DpBizException("DP-409-083", "请先发布发布物");
        }
        String format = isBlank(request.getFormat()) ? "SFT" : request.getFormat().toUpperCase();
        if (!TRAIN_FORMATS.contains(format)) {
            throw new DpBizException("DP-400-097", "训练格式仅支持 SFT/DPO/QA");
        }
        String code = isBlank(request.getPackageCode())
                ? DpCodeUtil.next("TR") : request.getPackageCode().trim();
        if (releaseDao.countTrainingCode(code) > 0) {
            throw new DpBizException("DP-409-084", "训练包编码已存在：" + code);
        }

        List<DpReleaseItemView> items = releaseDao.selectReleaseItemsAll(release.getId());
        long tokens = 0;
        for (DpReleaseItemView item : items) {
            String text = (item.getContent() == null ? "" : item.getContent())
                    + (item.getResultJson() == null ? "" : item.getResultJson());
            tokens += Math.max(1, text.length() / 4);
        }

        DpTrainingPackage pkg = new DpTrainingPackage();
        pkg.setReleaseId(release.getId());
        pkg.setPackageCode(code);
        pkg.setFormat(format);
        pkg.setSampleCount(release.getItemCount());
        pkg.setTokenEstimate(tokens);
        pkg.setChecksum(release.getContentHash());
        pkg.setStatus("READY");
        pkg.setCreateBy(DpRequestContext.currentUserId());
        releaseDao.insertTrainingPackage(pkg);
        governanceDao.insertLineage("RELEASE", String.valueOf(release.getId()),
                "TRAINING_PACKAGE", String.valueOf(pkg.getId()), "GENERATES");
        audit("TRAINING_PACKAGE", pkg.getId(), pkg.getPackageCode());
        return releaseDao.selectTrainingPackageById(pkg.getId());
    }

    // ---------------------------------------------------------------

    public List<DpEvalTarget> targets() {
        return releaseDao.selectEvalTargets();
    }

    @Transactional(rollbackFor = Exception.class)
    public DpEvalTarget createTarget(DpEvalTarget target) {
        DpRequestContext.requireAdmin();
        if (target == null || isBlank(target.getTargetName())) {
            throw new DpBizException("DP-400-120", "评测目标名称不能为空");
        }
        String type = isBlank(target.getTargetType()) ? "HTTP" : target.getTargetType().toUpperCase();
        if (!Arrays.asList("OPENAI", "DIFY", "RAG", "HTTP").contains(type)) {
            throw new DpBizException("DP-400-121", "目标类型仅支持 OPENAI/DIFY/RAG/HTTP");
        }
        String code = isBlank(target.getTargetCode())
                ? DpCodeUtil.next("TG") : target.getTargetCode().trim();
        if (releaseDao.countEvalTargetCode(code) > 0) {
            throw new DpBizException("DP-409-110", "评测目标编码已存在");
        }
        target.setTargetCode(code);
        target.setTargetType(type);
        target.setStatus("ENABLED");
        releaseDao.insertEvalTarget(target);
        audit("EVAL_TARGET", target.getId(), target.getTargetName());
        return releaseDao.selectEvalTargetById(target.getId());
    }

    public List<DpEvalRun> runs(Long evalSetId) {
        requireEvalSet(evalSetId);
        return releaseDao.selectEvalRuns(evalSetId);
    }

    public List<Map<String, Object>> runResults(Long runId) {
        DpEvalRun run = releaseDao.selectEvalRunById(runId);
        if (run == null) {
            throw new DpBizException("DP-404-052", "评测运行不存在");
        }
        return releaseDao.selectEvalResults(runId);
    }

    /**
     * 执行评测：有目标端点时真实调用，否则按 dry-run（用 ground truth 回填）跑通流程。
     */
    @Transactional(rollbackFor = Exception.class)
    public DpEvalRun createRun(Long evalSetId, DpEvalRunRequest request) {
        DpRequestContext.requireAdmin();
        DpEvalSet evalSet = requireEvalSet(evalSetId);
        List<DpEvalCase> cases = releaseDao.selectEvalCases(evalSetId);
        if (cases.isEmpty()) {
            throw new DpBizException("DP-400-122", "评测集没有用例");
        }
        DpEvalTarget target = null;
        if (request != null && request.getTargetId() != null) {
            target = releaseDao.selectEvalTargetById(request.getTargetId());
            if (target == null) {
                throw new DpBizException("DP-404-053", "评测目标不存在");
            }
        }
        DpEvalRun run = new DpEvalRun();
        run.setEvalSetId(evalSetId);
        run.setRunCode(DpCodeUtil.next("RUN"));
        run.setRunName(request == null || isBlank(request.getRunName())
                ? evalSet.getEvalName() + " 评测" : request.getRunName().trim());
        run.setTargetId(target == null ? null : target.getId());
        run.setModelName(request == null ? null : request.getModelName());
        run.setModelVersion(request == null ? null : request.getModelVersion());
        run.setTotalCases(cases.size());
        run.setStatus("RUNNING");
        run.setCreateBy(DpRequestContext.currentUserId());
        releaseDao.insertEvalRun(run);

        int passed = 0;
        double scoreSum = 0;
        boolean remote = target != null && !isBlank(target.getEndpoint());
        for (DpEvalCase evalCase : cases) {
            String truth = evalCase.getGroundTruth();
            String prediction = remote ? callTarget(target, evalCase.getQuestion()) : truth;
            boolean ok = evaluate(prediction, truth);
            double score = ok ? 100.0 : 0.0;
            Map<String, Object> detail = new LinkedHashMap<String, Object>();
            detail.put("mode", remote ? "HTTP" : "DRY_RUN");
            detail.put("target", target == null ? null : target.getTargetName());
            releaseDao.insertEvalResult(run.getId(), evalSetId, evalCase.getId(),
                    ok ? "1" : "0", BigDecimal.valueOf(score), prediction, toJson(detail));
            if (ok) {
                passed++;
            }
            scoreSum += score;
        }
        run.setPassedCases(passed);
        run.setPassRate(BigDecimal.valueOf(passed * 100.0 / cases.size())
                .setScale(2, BigDecimal.ROUND_HALF_UP));
        run.setAvgScore(BigDecimal.valueOf(scoreSum / cases.size())
                .setScale(2, BigDecimal.ROUND_HALF_UP));
        run.setStatus("COMPLETED");
        Map<String, Object> summary = new LinkedHashMap<String, Object>();
        summary.put("total", cases.size());
        summary.put("passed", passed);
        summary.put("mode", remote ? "HTTP" : "DRY_RUN");
        run.setDetailJson(toJson(summary));
        releaseDao.updateEvalRun(run);
        audit("EVAL_RUN", run.getId(), run.getRunCode());
        return releaseDao.selectEvalRunById(run.getId());
    }

    public List<Map<String, Object>> kbSyncs(Long packageId) {
        if (releaseDao.selectKbPackageById(packageId) == null) {
            throw new DpBizException("DP-404-054", "知识包不存在");
        }
        return releaseDao.selectKbSyncs(packageId);
    }

    /**
     * 知识包同步：B4 先登记同步任务并置为 SYNCED，真实向量库推送在对接阶段替换。
     */
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> syncKb(Long packageId, String targetType, String targetRef) {
        DpRequestContext.requireAdmin();
        DpKbPackage pkg = releaseDao.selectKbPackageById(packageId);
        if (pkg == null) {
            throw new DpBizException("DP-404-054", "知识包不存在");
        }
        String type = isBlank(targetType) ? "VECTOR" : targetType.toUpperCase();
        if (!Arrays.asList("VECTOR", "RAGFLOW", "DIFY").contains(type)) {
            throw new DpBizException("DP-400-123", "同步目标仅支持 VECTOR/RAGFLOW/DIFY");
        }
        releaseDao.insertKbSync(packageId, type, targetRef, "SUCCESS",
                "同步任务已登记（B4 模拟推送）");
        releaseDao.updateKbPackageStatus(packageId, "SYNCED");
        audit("KB_SYNC", packageId, type + " -> " + (targetRef == null ? "-" : targetRef));
        Map<String, Object> result = new LinkedHashMap<String, Object>();
        result.put("packageId", packageId);
        result.put("targetType", type);
        result.put("status", "SYNCED");
        return result;
    }

    // ---------------------------------------------------------------

    private String callTarget(DpEvalTarget target, String question) {
        HttpURLConnection connection = null;
        try {
            connection = (HttpURLConnection) new URL(target.getEndpoint()).openConnection();
            connection.setRequestMethod("POST");
            connection.setConnectTimeout(3000);
            connection.setReadTimeout(10000);
            connection.setDoOutput(true);
            connection.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
            Map<String, Object> payload = new LinkedHashMap<String, Object>();
            payload.put("input", question);
            payload.put("question", question);
            OutputStream out = connection.getOutputStream();
            out.write(toJson(payload).getBytes(StandardCharsets.UTF_8));
            out.flush();
            out.close();
            int code = connection.getResponseCode();
            InputStream stream = code >= 400 ? connection.getErrorStream() : connection.getInputStream();
            if (stream == null) {
                return null;
            }
            BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line);
            }
            reader.close();
            if (code >= 400) {
                return null;
            }
            String body = sb.toString();
            try {
                JsonNode node = objectMapper.readTree(body);
                for (String field : new String[]{"output", "answer", "result", "text"}) {
                    if (node.has(field)) {
                        return node.get(field).asText();
                    }
                }
            } catch (Exception ignored) {
                // 非 JSON 响应直接按文本比较
            }
            return body;
        } catch (Exception e) {
            return null;
        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }
    }

    private boolean evaluate(String prediction, String truth) {
        if (prediction == null || truth == null) {
            return false;
        }
        String p = prediction.trim();
        String t = truth.trim();
        if (p.isEmpty() || t.isEmpty()) {
            return false;
        }
        return p.equals(t) || p.contains(t) || t.contains(p);
    }

    private void audit(String action, Long bizId, String detail) {
        governanceDao.insertAudit("RELEASE", action, "DP_RELEASE", String.valueOf(bizId), detail,
                DpRequestContext.currentUserId(), DpRequestContext.currentUserName(), null);
    }

    private DpRelease requireRelease(Long id) {
        DpRelease release = releaseDao.selectReleaseById(id);
        if (release == null) {
            throw new DpBizException("DP-404-050", "发布物不存在");
        }
        return release;
    }

    private DpEvalSet requireEvalSet(Long id) {
        DpEvalSet evalSet = releaseDao.selectEvalSetById(id);
        if (evalSet == null) {
            throw new DpBizException("DP-404-051", "评测集不存在");
        }
        return evalSet;
    }

    /**
     * 按比例切分，返回 TRAIN/VAL/TEST；未配置比例时返回 null（不切分）。
     */
    private String assignSplit(String splitJson, int index, int total) {
        if (isBlank(splitJson)) {
            return null;
        }
        try {
            JsonNode node = objectMapper.readTree(splitJson);
            double train = node.path("TRAIN").asDouble(0.8);
            double val = node.path("VAL").asDouble(0.1);
            double ratio = total <= 0 ? 0 : (double) index / total;
            if (ratio < train) {
                return "TRAIN";
            }
            if (ratio < train + val) {
                return "VAL";
            }
            return "TEST";
        } catch (Exception e) {
            throw new DpBizException("DP-400-086", "切分比例 JSON 格式不正确");
        }
    }

    private String writeExportFile(String releaseCode, String format, String content) {
        try {
            String month = new SimpleDateFormat("yyyyMM").format(new Date());
            Path dir = new File(fileDir, "exports/" + month).getAbsoluteFile().toPath();
            Files.createDirectories(dir);
            String stamp = new SimpleDateFormat("yyyyMMddHHmmssSSS").format(new Date());
            Path file = dir.resolve(releaseCode + "-" + format + "-" + stamp + ".jsonl");
            Files.write(file, content.getBytes(StandardCharsets.UTF_8));
            String url = "/dp-files/exports/" + month + "/" + file.getFileName();
            return url;
        } catch (Exception e) {
            throw new DpBizException("DP-500-010", "导出文件写入失败：" + e.getMessage());
        }
    }

    private String toJson(Map<String, Object> value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (Exception e) {
            throw new DpBizException("DP-500-011", "JSON 序列化失败");
        }
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}
