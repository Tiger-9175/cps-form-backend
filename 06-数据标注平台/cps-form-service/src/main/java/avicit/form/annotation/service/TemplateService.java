package avicit.form.annotation.service;

import com.baomidou.dynamic.datasource.annotation.DS;

import avicit.form.annotation.common.BizException;
import avicit.form.annotation.common.CodeUtil;
import avicit.form.annotation.common.PageParam;
import avicit.form.annotation.common.PageResult;
import avicit.form.annotation.common.RequestContext;
import avicit.form.annotation.dao.TemplateDao;
import avicit.form.annotation.dto.TemplateRequest;
import avicit.form.annotation.entity.AnTemplate;
import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 标注模板服务：模板是"题目 Schema 的一等公民"，列表/表单/标注器都读同一份定义。
 */
@DS("lcqd")
@Service("antemplateService")
public class TemplateService {

    @Autowired
    private TemplateDao templateDao;

    @Autowired
    private LogService logService;

    public PageResult<AnTemplate> page(String keyword, String dataType, String status,
                                       Integer pageNum, Integer pageSize) {
        int num = PageParam.pageNum(pageNum);
        int size = PageParam.pageSize(pageSize);
        int offset = PageParam.offset(num, size);
        List<AnTemplate> rows = templateDao.selectPage(keyword, dataType, status, offset, size);
        long total = templateDao.selectCount(keyword, dataType, status);
        return new PageResult<AnTemplate>(rows, total, num, size);
    }

    public List<AnTemplate> list(String dataType, boolean onlyPublished) {
        return templateDao.selectList(dataType, onlyPublished);
    }

    public AnTemplate detail(Long id) {
        AnTemplate template = templateDao.selectById(id);
        if (template == null) {
            throw new BizException("模板不存在或已删除");
        }
        return template;
    }

    @Transactional(rollbackFor = Exception.class)
    public AnTemplate create(TemplateRequest request) {
        validate(request, true);
        String code = trim(request.getTemplateCode());
        if (code == null) {
            code = CodeUtil.next("TPL");
        }
        if (templateDao.countByCode(code, null) > 0) {
            throw new BizException("模板编码已存在：" + code);
        }

        AnTemplate template = new AnTemplate();
        template.setTemplateCode(code);
        template.setTemplateName(request.getTemplateName().trim());
        template.setDataType(request.getDataType());
        template.setTaskType(request.getTaskType());
        template.setDescription(request.getDescription());
        template.setSchemaJson(request.getSchemaJson());
        template.setLabelCount(countLabels(request.getSchemaJson()));
        template.setVersion(trim(request.getVersion()) == null ? "v1.0" : request.getVersion().trim());
        template.setStatus("DRAFT");
        template.setRemark(request.getRemark());
        template.setCreateBy(RequestContext.currentOperator());
        templateDao.insert(template);

        logService.record("TEMPLATE", "CREATE", "TEMPLATE", template.getId(), template.getTemplateName());
        return templateDao.selectById(template.getId());
    }

    @Transactional(rollbackFor = Exception.class)
    public void update(Long id, TemplateRequest request) {
        AnTemplate exists = detail(id);
        validate(request, false);

        AnTemplate template = new AnTemplate();
        template.setId(exists.getId());
        template.setTemplateName(request.getTemplateName() == null
                ? exists.getTemplateName() : request.getTemplateName().trim());
        template.setDataType(request.getDataType() == null ? exists.getDataType() : request.getDataType());
        template.setTaskType(request.getTaskType() == null ? exists.getTaskType() : request.getTaskType());
        template.setDescription(request.getDescription() == null ? exists.getDescription() : request.getDescription());
        template.setSchemaJson(request.getSchemaJson() == null ? exists.getSchemaJson() : request.getSchemaJson());
        template.setLabelCount(request.getSchemaJson() == null
                ? exists.getLabelCount() : countLabels(request.getSchemaJson()));
        template.setVersion(request.getVersion() == null ? exists.getVersion() : request.getVersion().trim());
        template.setRemark(request.getRemark() == null ? exists.getRemark() : request.getRemark());
        template.setUpdateBy(RequestContext.currentOperator());

        checkTypePair(template.getDataType(), template.getTaskType());
        // 已被任务引用的模板不允许改题型（否则历史任务无法渲染）
        if (templateDao.countTaskRefs(id) > 0
                && (!template.getDataType().equals(exists.getDataType())
                    || !template.getTaskType().equals(exists.getTaskType()))) {
            throw new BizException("该模板已被任务引用，不能修改数据类型/任务类型");
        }
        templateDao.update(template);
        logService.record("TEMPLATE", "UPDATE", "TEMPLATE", id, template.getTemplateName());
    }

    @Transactional(rollbackFor = Exception.class)
    public void changeStatus(Long id, String status) {
        AnTemplate template = detail(id);
        if (!"PUBLISHED".equals(status) && !"OFFLINE".equals(status) && !"DRAFT".equals(status)) {
            throw new BizException("非法的模板状态：" + status);
        }
        if ("PUBLISHED".equals(status)
                && (template.getSchemaJson() == null || template.getSchemaJson().trim().isEmpty())) {
            throw new BizException("模板未配置 Schema，不能发布");
        }
        templateDao.updateStatus(id, status, RequestContext.currentOperator());
        logService.record("TEMPLATE", status, "TEMPLATE", id, template.getTemplateName());
    }

    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        AnTemplate template = detail(id);
        if (templateDao.countTaskRefs(id) > 0) {
            throw new BizException("该模板已被任务引用，不能删除；请改为下线");
        }
        templateDao.deleteById(id);
        logService.record("TEMPLATE", "DELETE", "TEMPLATE", id, template.getTemplateName());
    }

    // ---------------------------------------------------------------

    /**
     * @param requireName 新增时必填；编辑允许只传变更字段
     */
    private void validate(TemplateRequest request, boolean requireName) {
        if (request == null) {
            throw new BizException("请求体不能为空");
        }
        if (requireName && trim(request.getTemplateName()) == null) {
            throw new BizException("模板名称不能为空");
        }
        if (requireName && (trim(request.getDataType()) == null || trim(request.getTaskType()) == null)) {
            throw new BizException("数据类型与任务类型不能为空");
        }
        if (trim(request.getDataType()) != null && trim(request.getTaskType()) != null) {
            checkTypePair(request.getDataType(), request.getTaskType());
        }
        if (request.getSchemaJson() != null && !request.getSchemaJson().trim().isEmpty()) {
            try {
                JSON.parse(request.getSchemaJson());
            } catch (Exception e) {
                throw new BizException("Schema 不是合法 JSON：" + e.getMessage());
            }
        }
    }

    /** 模态与题型必须匹配，避免"音频任务配框选模板"这类无效组合。 */
    public static void checkTypePair(String dataType, String taskType) {
        boolean ok;
        if ("BBOX".equals(taskType) || "SEG".equals(taskType) || "FRAME_TAG".equals(taskType)) {
            ok = "IMAGE".equals(dataType) || ("FRAME_TAG".equals(taskType) && "VIDEO".equals(dataType));
        } else if ("NER".equals(taskType)) {
            ok = "TEXT".equals(dataType);
        } else if ("TRANSCRIPT".equals(taskType)) {
            ok = "AUDIO".equals(dataType);
        } else if ("CLS".equals(taskType)) {
            ok = "TEXT".equals(dataType) || "IMAGE".equals(dataType) || "VIDEO".equals(dataType);
        } else if ("FORM".equals(taskType)) {
            ok = "DOC".equals(dataType);
        } else {
            ok = false;
        }
        if (!ok) {
            throw new BizException("数据类型与任务类型不匹配：" + dataType + " / " + taskType);
        }
    }

    private int countLabels(String schemaJson) {
        if (schemaJson == null || schemaJson.trim().isEmpty()) {
            return 0;
        }
        try {
            JSONObject schema = JSON.parseObject(schemaJson);
            JSONArray labels = schema.getJSONArray("labels");
            return labels == null ? 0 : labels.size();
        } catch (Exception e) {
            return 0;
        }
    }

    private String trim(String value) {
        return value == null || value.trim().isEmpty() ? null : value.trim();
    }
}
