package avicit.form.dataproduct.spec.application;

import avicit.form.dataproduct.common.api.DpPageParam;
import avicit.form.dataproduct.common.api.DpPageResult;
import avicit.form.dataproduct.common.context.DpRequestContext;
import avicit.form.dataproduct.common.exception.DpBizException;
import avicit.form.dataproduct.common.util.DpCodeUtil;
import avicit.form.dataproduct.common.util.DpTaskTypeDict;
import avicit.form.dataproduct.spec.dao.DpSpecDao;
import avicit.form.dataproduct.spec.domain.DpGuideline;
import avicit.form.dataproduct.spec.domain.DpLabel;
import avicit.form.dataproduct.spec.domain.DpLabelSet;
import avicit.form.dataproduct.spec.domain.DpTemplate;
import avicit.form.dataproduct.spec.dto.DpGuidelineRequest;
import avicit.form.dataproduct.spec.dto.DpLabelRequest;
import avicit.form.dataproduct.spec.dto.DpLabelSetRequest;
import avicit.form.dataproduct.spec.dto.DpTemplateRequest;
import com.baomidou.dynamic.datasource.annotation.DS;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 标注模板 / 标签集 / 规范应用服务。
 *
 * <p>状态机：DRAFT → PUBLISHED → OFFLINE；只有 DRAFT 可编辑，发布后只能下线。</p>
 */
@DS("lcqd")
@Service("dpSpecService")
public class DpSpecService {

    private static final Set<String> DATA_TYPES = new LinkedHashSet<String>();

    static {
        DATA_TYPES.add("IMAGE");
        DATA_TYPES.add("TEXT");
        DATA_TYPES.add("AUDIO");
        DATA_TYPES.add("VIDEO");
        DATA_TYPES.add("DOC");
    }

    @Autowired
    private DpSpecDao specDao;

    // ---------------------------------------------------------------
    // 标签集
    // ---------------------------------------------------------------

    public DpPageResult<DpLabelSet> labelSetPage(String keyword, String dataType, String status,
                                                 Integer pageNum, Integer pageSize) {
        int num = DpPageParam.pageNum(pageNum);
        int size = DpPageParam.pageSize(pageSize);
        List<DpLabelSet> items = specDao.selectLabelSetPage(keyword, dataType, status,
                DpPageParam.offset(num, size), size);
        long total = specDao.countLabelSet(keyword, dataType, status);
        return DpPageResult.of(items, total, num, size);
    }

    public Map<String, Object> labelSetDetail(Long id) {
        DpLabelSet labelSet = requireLabelSet(id);
        Map<String, Object> result = new LinkedHashMap<String, Object>();
        result.put("labelSet", labelSet);
        result.put("labels", specDao.selectLabels(id));
        return result;
    }

    public List<DpLabel> labels(Long labelSetId) {
        requireLabelSet(labelSetId);
        return specDao.selectLabels(labelSetId);
    }

    @Transactional(rollbackFor = Exception.class)
    public DpLabelSet createLabelSet(DpLabelSetRequest request) {
        DpRequestContext.requireAdmin();
        if (request == null || isBlank(request.getLabelSetName())) {
            throw new DpBizException("DP-400-030", "标签集名称不能为空");
        }
        if (isBlank(request.getDataType()) || !DATA_TYPES.contains(request.getDataType())) {
            throw new DpBizException("DP-400-031", "数据类型仅支持 IMAGE/TEXT/AUDIO/VIDEO/DOC");
        }
        String code = isBlank(request.getLabelSetCode())
                ? DpCodeUtil.next("LS") : request.getLabelSetCode().trim();
        if (specDao.countLabelSetCode(code, null) > 0) {
            throw new DpBizException("DP-409-020", "标签集编码已存在：" + code);
        }

        DpLabelSet labelSet = new DpLabelSet();
        labelSet.setLabelSetCode(code);
        labelSet.setLabelSetName(request.getLabelSetName().trim());
        labelSet.setDataType(request.getDataType());
        labelSet.setStatus("DRAFT");
        labelSet.setCreateBy(DpRequestContext.currentUserId());
        labelSet.setRemark(request.getRemark());
        specDao.insertLabelSet(labelSet);

        if (request.getLabels() != null) {
            for (DpLabelRequest labelRequest : request.getLabels()) {
                insertLabel(labelSet.getId(), labelRequest);
            }
        }
        return specDao.selectLabelSetById(labelSet.getId());
    }

    @Transactional(rollbackFor = Exception.class)
    public void updateLabelSet(Long id, DpLabelSetRequest request) {
        DpRequestContext.requireAdmin();
        DpLabelSet labelSet = requireLabelSet(id);
        requireDraft(labelSet.getStatus(), "标签集");
        if (request == null) {
            throw new DpBizException("DP-400-032", "请求体不能为空");
        }
        labelSet.setLabelSetName(isBlank(request.getLabelSetName())
                ? labelSet.getLabelSetName() : request.getLabelSetName().trim());
        labelSet.setRemark(request.getRemark() == null ? labelSet.getRemark() : request.getRemark());
        specDao.updateLabelSet(labelSet);
    }

    @Transactional(rollbackFor = Exception.class)
    public DpLabelSet publishLabelSet(Long id) {
        DpRequestContext.requireAdmin();
        DpLabelSet labelSet = requireLabelSet(id);
        requireDraft(labelSet.getStatus(), "标签集");
        if (labelSet.getLabelCount() == null || labelSet.getLabelCount() <= 0) {
            throw new DpBizException("DP-400-033", "标签集至少需要一个标签才能发布");
        }
        specDao.updateLabelSetStatus(id, "PUBLISHED");
        return specDao.selectLabelSetById(id);
    }

    @Transactional(rollbackFor = Exception.class)
    public DpLabelSet offlineLabelSet(Long id) {
        DpRequestContext.requireAdmin();
        DpLabelSet labelSet = requireLabelSet(id);
        if (!"PUBLISHED".equals(labelSet.getStatus())) {
            throw new DpBizException("DP-409-021", "只有已发布的标签集可以下线");
        }
        specDao.updateLabelSetStatus(id, "OFFLINE");
        return specDao.selectLabelSetById(id);
    }

    @Transactional(rollbackFor = Exception.class)
    public DpLabel addLabel(Long labelSetId, DpLabelRequest request) {
        DpRequestContext.requireAdmin();
        DpLabelSet labelSet = requireLabelSet(labelSetId);
        requireDraft(labelSet.getStatus(), "标签集");
        return insertLabel(labelSetId, request);
    }

    @Transactional(rollbackFor = Exception.class)
    public void updateLabel(Long labelId, DpLabelRequest request) {
        DpRequestContext.requireAdmin();
        DpLabel label = requireLabel(labelId);
        DpLabelSet labelSet = requireLabelSet(label.getLabelSetId());
        requireDraft(labelSet.getStatus(), "标签集");
        if (request == null) {
            throw new DpBizException("DP-400-034", "请求体不能为空");
        }
        label.setLabelName(isBlank(request.getLabelName())
                ? label.getLabelName() : request.getLabelName().trim());
        label.setColor(request.getColor() == null ? label.getColor() : request.getColor());
        label.setParentKey(request.getParentKey() == null ? label.getParentKey() : request.getParentKey());
        label.setSortNo(request.getSortNo() == null ? label.getSortNo() : request.getSortNo());
        label.setMetaJson(request.getMetaJson() == null ? label.getMetaJson() : request.getMetaJson());
        specDao.updateLabel(label);
    }

    @Transactional(rollbackFor = Exception.class)
    public void deleteLabel(Long labelId) {
        DpRequestContext.requireAdmin();
        DpLabel label = requireLabel(labelId);
        DpLabelSet labelSet = requireLabelSet(label.getLabelSetId());
        requireDraft(labelSet.getStatus(), "标签集");
        specDao.deleteLabel(labelId);
    }

    // ---------------------------------------------------------------
    // 模板
    // ---------------------------------------------------------------

    public DpPageResult<DpTemplate> templatePage(String keyword, String dataType, String taskType,
                                                 String status, Integer pageNum, Integer pageSize) {
        int num = DpPageParam.pageNum(pageNum);
        int size = DpPageParam.pageSize(pageSize);
        List<DpTemplate> items = specDao.selectTemplatePage(keyword, dataType, taskType, status,
                DpPageParam.offset(num, size), size);
        long total = specDao.countTemplate(keyword, dataType, taskType, status);
        return DpPageResult.of(items, total, num, size);
    }

    public Map<String, Object> templateDetail(Long id) {
        DpTemplate template = requireTemplate(id);
        Map<String, Object> result = new LinkedHashMap<String, Object>();
        result.put("template", template);
        if (template.getLabelSetId() != null) {
            result.put("labels", specDao.selectLabels(template.getLabelSetId()));
        }
        result.put("guidelines", specDao.selectGuidelines(id));
        return result;
    }

    @Transactional(rollbackFor = Exception.class)
    public DpTemplate createTemplate(DpTemplateRequest request) {
        DpRequestContext.requireAdmin();
        if (request == null || isBlank(request.getTemplateName())) {
            throw new DpBizException("DP-400-040", "模板名称不能为空");
        }
        if (isBlank(request.getDataType()) || !DATA_TYPES.contains(request.getDataType())) {
            throw new DpBizException("DP-400-041", "数据类型仅支持 IMAGE/TEXT/AUDIO/VIDEO/DOC");
        }
        if (isBlank(request.getTaskType())) {
            throw new DpBizException("DP-400-042", "题型不能为空");
        }
        String taskType = request.getTaskType().trim().toUpperCase();
        if (!DpTaskTypeDict.contains(taskType)) {
            throw new DpBizException("DP-400-042", "题型不支持：" + taskType);
        }
        if (request.getLabelSetId() != null) {
            requireLabelSet(request.getLabelSetId());
        }
        String code = isBlank(request.getTemplateCode())
                ? DpCodeUtil.next("TPL") : request.getTemplateCode().trim();
        if (specDao.countTemplateCode(code, null) > 0) {
            throw new DpBizException("DP-409-030", "模板编码已存在：" + code);
        }

        DpTemplate template = new DpTemplate();
        template.setTemplateCode(code);
        template.setTemplateName(request.getTemplateName().trim());
        template.setDataType(request.getDataType());
        template.setTaskType(taskType);
        template.setLabelSetId(request.getLabelSetId());
        template.setSchemaJson(request.getSchemaJson());
        template.setDescription(request.getDescription());
        template.setStatus("DRAFT");
        template.setCreateBy(DpRequestContext.currentUserId());
        specDao.insertTemplate(template);
        return specDao.selectTemplateById(template.getId());
    }

    @Transactional(rollbackFor = Exception.class)
    public void updateTemplate(Long id, DpTemplateRequest request) {
        DpRequestContext.requireAdmin();
        DpTemplate template = requireTemplate(id);
        requireDraft(template.getStatus(), "模板");
        if (request == null) {
            throw new DpBizException("DP-400-043", "请求体不能为空");
        }
        if (request.getLabelSetId() != null) {
            requireLabelSet(request.getLabelSetId());
            template.setLabelSetId(request.getLabelSetId());
        }
        template.setTemplateName(isBlank(request.getTemplateName())
                ? template.getTemplateName() : request.getTemplateName().trim());
        template.setDataType(isBlank(request.getDataType())
                ? template.getDataType() : request.getDataType());
        if (!isBlank(request.getTaskType())) {
            String taskType = request.getTaskType().trim().toUpperCase();
            if (!DpTaskTypeDict.contains(taskType)) {
                throw new DpBizException("DP-400-042", "题型不支持：" + taskType);
            }
            template.setTaskType(taskType);
        }
        template.setSchemaJson(request.getSchemaJson() == null
                ? template.getSchemaJson() : request.getSchemaJson());
        template.setDescription(request.getDescription() == null
                ? template.getDescription() : request.getDescription());
        template.setUpdateBy(DpRequestContext.currentUserId());
        specDao.updateTemplate(template);
    }

    @Transactional(rollbackFor = Exception.class)
    public DpTemplate publishTemplate(Long id) {
        DpRequestContext.requireAdmin();
        DpTemplate template = requireTemplate(id);
        requireDraft(template.getStatus(), "模板");
        if (template.getLabelSetId() == null) {
            throw new DpBizException("DP-400-044", "模板必须绑定标签集才能发布");
        }
        DpLabelSet labelSet = requireLabelSet(template.getLabelSetId());
        if (!"PUBLISHED".equals(labelSet.getStatus())) {
            throw new DpBizException("DP-409-031", "请先发布标签集：" + labelSet.getLabelSetCode());
        }
        specDao.updateTemplateStatus(id, "PUBLISHED", DpRequestContext.currentUserId());
        return specDao.selectTemplateById(id);
    }

    @Transactional(rollbackFor = Exception.class)
    public DpTemplate offlineTemplate(Long id) {
        DpRequestContext.requireAdmin();
        DpTemplate template = requireTemplate(id);
        if (!"PUBLISHED".equals(template.getStatus())) {
            throw new DpBizException("DP-409-032", "只有已发布的模板可以下线");
        }
        specDao.updateTemplateStatus(id, "OFFLINE", DpRequestContext.currentUserId());
        return specDao.selectTemplateById(id);
    }

    // ---------------------------------------------------------------
    // 规范
    // ---------------------------------------------------------------

    public List<DpGuideline> guidelines(Long templateId) {
        requireTemplate(templateId);
        return specDao.selectGuidelines(templateId);
    }

    @Transactional(rollbackFor = Exception.class)
    public DpGuideline createGuideline(Long templateId, DpGuidelineRequest request) {
        DpRequestContext.requireAdmin();
        requireTemplate(templateId);
        if (request == null || isBlank(request.getTitle())) {
            throw new DpBizException("DP-400-050", "规范标题不能为空");
        }
        String versionNo = isBlank(request.getVersionNo()) ? "v1.0" : request.getVersionNo().trim();
        if (specDao.countGuidelineVersion(templateId, versionNo, null) > 0) {
            throw new DpBizException("DP-409-040", "规范版本已存在：" + versionNo);
        }
        DpGuideline guideline = new DpGuideline();
        guideline.setTemplateId(templateId);
        guideline.setVersionNo(versionNo);
        guideline.setTitle(request.getTitle().trim());
        guideline.setContent(request.getContent());
        guideline.setExamplesJson(request.getExamplesJson());
        guideline.setStatus("DRAFT");
        guideline.setCreateBy(DpRequestContext.currentUserId());
        specDao.insertGuideline(guideline);
        return specDao.selectGuidelineById(guideline.getId());
    }

    @Transactional(rollbackFor = Exception.class)
    public void updateGuideline(Long id, DpGuidelineRequest request) {
        DpRequestContext.requireAdmin();
        DpGuideline guideline = requireGuideline(id);
        requireDraft(guideline.getStatus(), "规范");
        if (request == null) {
            throw new DpBizException("DP-400-051", "请求体不能为空");
        }
        guideline.setTitle(isBlank(request.getTitle()) ? guideline.getTitle() : request.getTitle().trim());
        guideline.setContent(request.getContent() == null ? guideline.getContent() : request.getContent());
        guideline.setExamplesJson(request.getExamplesJson() == null
                ? guideline.getExamplesJson() : request.getExamplesJson());
        specDao.updateGuideline(guideline);
    }

    @Transactional(rollbackFor = Exception.class)
    public DpGuideline publishGuideline(Long id) {
        DpRequestContext.requireAdmin();
        DpGuideline guideline = requireGuideline(id);
        requireDraft(guideline.getStatus(), "规范");
        specDao.updateGuidelineStatus(id, "PUBLISHED");
        return specDao.selectGuidelineById(id);
    }

    @Transactional(rollbackFor = Exception.class)
    public DpGuideline offlineGuideline(Long id) {
        DpRequestContext.requireAdmin();
        DpGuideline guideline = requireGuideline(id);
        if (!"PUBLISHED".equals(guideline.getStatus())) {
            throw new DpBizException("DP-409-041", "只有已发布的规范可以下线");
        }
        specDao.updateGuidelineStatus(id, "OFFLINE");
        return specDao.selectGuidelineById(id);
    }

    // ---------------------------------------------------------------

    private DpLabel insertLabel(Long labelSetId, DpLabelRequest request) {
        if (request == null || isBlank(request.getLabelName())) {
            throw new DpBizException("DP-400-035", "标签名称不能为空");
        }
        String key = isBlank(request.getLabelKey())
                ? "L" + System.currentTimeMillis() : request.getLabelKey().trim();
        if (specDao.countLabelKey(labelSetId, key, null) > 0) {
            throw new DpBizException("DP-409-022", "标签键已存在：" + key);
        }
        DpLabel label = new DpLabel();
        label.setLabelSetId(labelSetId);
        label.setLabelKey(key);
        label.setLabelName(request.getLabelName().trim());
        label.setColor(request.getColor());
        label.setParentKey(request.getParentKey());
        label.setSortNo(request.getSortNo() == null ? 0 : request.getSortNo());
        label.setMetaJson(request.getMetaJson());
        specDao.insertLabel(label);
        return specDao.selectLabelById(label.getId());
    }

    private DpLabelSet requireLabelSet(Long id) {
        DpLabelSet labelSet = specDao.selectLabelSetById(id);
        if (labelSet == null) {
            throw new DpBizException("DP-404-020", "标签集不存在");
        }
        return labelSet;
    }

    private DpLabel requireLabel(Long id) {
        DpLabel label = specDao.selectLabelById(id);
        if (label == null) {
            throw new DpBizException("DP-404-021", "标签不存在");
        }
        return label;
    }

    private DpTemplate requireTemplate(Long id) {
        DpTemplate template = specDao.selectTemplateById(id);
        if (template == null) {
            throw new DpBizException("DP-404-022", "模板不存在");
        }
        return template;
    }

    private DpGuideline requireGuideline(Long id) {
        DpGuideline guideline = specDao.selectGuidelineById(id);
        if (guideline == null) {
            throw new DpBizException("DP-404-023", "规范不存在");
        }
        return guideline;
    }

    private void requireDraft(String status, String subject) {
        if (!"DRAFT".equals(status)) {
            throw new DpBizException("DP-409-023", subject + "已发布或已下线，不能再修改");
        }
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}
