package avicit.form.annotation.service;

import com.baomidou.dynamic.datasource.annotation.DS;

import avicit.form.annotation.common.BizException;
import avicit.form.annotation.common.PageParam;
import avicit.form.annotation.common.PageResult;
import avicit.form.annotation.common.RequestContext;
import avicit.form.annotation.dao.GuidelineDao;
import avicit.form.annotation.dao.TemplateDao;
import avicit.form.annotation.dto.GuidelineRequest;
import avicit.form.annotation.entity.AnGuideline;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Date;
import java.util.List;

/** 标注规范服务：版本化、绑定模板、发布后冻结。 */
@DS("lcqd")
@Service("anguidelineService")
public class GuidelineService {

    @Autowired
    private GuidelineDao guidelineDao;

    @Autowired
    private TemplateDao templateDao;

    @Autowired
    private LogService logService;

    public PageResult<AnGuideline> page(Long templateId, String status, String keyword,
                                        Integer pageNum, Integer pageSize) {
        int num = PageParam.pageNum(pageNum);
        int size = PageParam.pageSize(pageSize);
        List<AnGuideline> rows = guidelineDao.selectPage(templateId, status, keyword,
                PageParam.offset(num, size), size);
        return new PageResult<AnGuideline>(rows,
                guidelineDao.countPage(templateId, status, keyword), num, size);
    }

    public AnGuideline detail(Long id) {
        AnGuideline guideline = guidelineDao.selectById(id);
        if (guideline == null) {
            throw new BizException("标注规范不存在");
        }
        return guideline;
    }

    @Transactional(rollbackFor = Exception.class)
    public AnGuideline create(GuidelineRequest request) {
        validate(request, true);
        if (guidelineDao.countByVersion(request.getTemplateId(), request.getVersion(), null) > 0) {
            throw new BizException("该模板下版本已存在：" + request.getVersion());
        }
        AnGuideline guideline = new AnGuideline();
        guideline.setTemplateId(request.getTemplateId());
        guideline.setVersion(request.getVersion().trim());
        guideline.setTitle(request.getTitle().trim());
        guideline.setContent(request.getContent());
        guideline.setExamplesJson(request.getExamplesJson());
        guideline.setEffectiveTime(request.getEffectiveTime());
        guideline.setStatus("DRAFT");
        guideline.setCreateBy(RequestContext.currentOperator());
        guideline.setRemark(request.getRemark());
        guidelineDao.insert(guideline);

        logService.record("GUIDELINE", "CREATE", "GUIDELINE", guideline.getId(),
                guideline.getTitle() + " / " + guideline.getVersion());
        return guidelineDao.selectById(guideline.getId());
    }

    @Transactional(rollbackFor = Exception.class)
    public AnGuideline update(Long id, GuidelineRequest request) {
        AnGuideline current = detail(id);
        if (!"DRAFT".equals(current.getStatus())) {
            throw new BizException("只有 DRAFT 规范可以编辑；已发布规范请新建版本");
        }
        validate(request, false);
        if (request.getVersion() != null && request.getVersion().trim().length() > 0
                && guidelineDao.countByVersion(current.getTemplateId(),
                request.getVersion().trim(), id) > 0) {
            throw new BizException("该模板下版本已存在：" + request.getVersion());
        }
        current.setVersion(trim(request.getVersion()) == null ? current.getVersion() : request.getVersion().trim());
        current.setTitle(trim(request.getTitle()) == null ? current.getTitle() : request.getTitle().trim());
        current.setContent(request.getContent() == null ? current.getContent() : request.getContent());
        current.setExamplesJson(request.getExamplesJson() == null ? current.getExamplesJson() : request.getExamplesJson());
        current.setEffectiveTime(request.getEffectiveTime() == null ? current.getEffectiveTime() : request.getEffectiveTime());
        current.setRemark(request.getRemark() == null ? current.getRemark() : request.getRemark());
        current.setUpdateBy(RequestContext.currentOperator());
        guidelineDao.update(current);

        logService.record("GUIDELINE", "UPDATE", "GUIDELINE", id, current.getTitle());
        return guidelineDao.selectById(id);
    }

    @Transactional(rollbackFor = Exception.class)
    public void publish(Long id) {
        AnGuideline guideline = detail(id);
        if (!"DRAFT".equals(guideline.getStatus())) {
            throw new BizException("只有 DRAFT 规范可以发布");
        }
        if (isBlank(guideline.getContent())) {
            throw new BizException("规范正文不能为空");
        }
        guideline.setEffectiveTime(guideline.getEffectiveTime() == null ? new Date() : guideline.getEffectiveTime());
        guideline.setUpdateBy(RequestContext.currentOperator());
        guidelineDao.update(guideline);
        guidelineDao.updateStatus(id, "PUBLISHED", RequestContext.currentOperator());
        logService.record("GUIDELINE", "PUBLISH", "GUIDELINE", id, guideline.getTitle());
    }

    @Transactional(rollbackFor = Exception.class)
    public void offline(Long id) {
        AnGuideline guideline = detail(id);
        if (!"PUBLISHED".equals(guideline.getStatus())) {
            throw new BizException("只有 PUBLISHED 规范可以下线");
        }
        guidelineDao.updateStatus(id, "OFFLINE", RequestContext.currentOperator());
        logService.record("GUIDELINE", "OFFLINE", "GUIDELINE", id, guideline.getTitle());
    }

    // ---------------------------------------------------------------

    private void validate(GuidelineRequest request, boolean requireAll) {
        if (request == null) {
            throw new BizException("请求体不能为空");
        }
        if (requireAll && request.getTemplateId() == null) {
            throw new BizException("请选择模板");
        }
        if (requireAll && isBlank(request.getVersion())) {
            throw new BizException("版本不能为空");
        }
        if (requireAll && isBlank(request.getTitle())) {
            throw new BizException("标题不能为空");
        }
        if (request.getTemplateId() != null && templateDao.selectById(request.getTemplateId()) == null) {
            throw new BizException("模板不存在");
        }
    }

    private String trim(String value) {
        return value == null || value.trim().isEmpty() ? null : value.trim();
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}
