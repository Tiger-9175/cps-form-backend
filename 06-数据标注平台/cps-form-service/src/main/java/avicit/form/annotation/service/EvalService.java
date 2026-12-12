package avicit.form.annotation.service;

import com.baomidou.dynamic.datasource.annotation.DS;

import avicit.form.annotation.common.BizException;
import avicit.form.annotation.common.CodeUtil;
import avicit.form.annotation.common.PageParam;
import avicit.form.annotation.common.PageResult;
import avicit.form.annotation.common.RequestContext;
import avicit.form.annotation.dao.EvalDao;
import avicit.form.annotation.dao.ReleaseDao;
import avicit.form.annotation.dto.EvalCaseRequest;
import avicit.form.annotation.dto.EvalSetRequest;
import avicit.form.annotation.entity.AnEvalCase;
import avicit.form.annotation.entity.AnEvalSet;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 评测集服务：问题/标准答案的版本化容器，供模型与 RAG 回归使用。 */
@DS("lcqd")
@Service("anevalService")
public class EvalService {

    @Autowired
    private EvalDao evalDao;

    @Autowired
    private ReleaseDao releaseDao;

    @Autowired
    private LogService logService;

    public PageResult<AnEvalSet> page(String evalType, String status, String keyword,
                                      Integer pageNum, Integer pageSize) {
        int num = PageParam.pageNum(pageNum);
        int size = PageParam.pageSize(pageSize);
        List<AnEvalSet> rows = evalDao.selectPage(evalType, status, keyword,
                PageParam.offset(num, size), size);
        return new PageResult<AnEvalSet>(rows,
                evalDao.countPage(evalType, status, keyword), num, size);
    }

    public Map<String, Object> detail(Long id) {
        AnEvalSet evalSet = require(id);
        Map<String, Object> result = new LinkedHashMap<String, Object>();
        result.put("evalSet", evalSet);
        result.put("cases", evalDao.selectCases(id));
        return result;
    }

    @Transactional(rollbackFor = Exception.class)
    public AnEvalSet create(EvalSetRequest request) {
        if (request == null || isBlank(request.getEvalName())) {
            throw new BizException("评测集名称不能为空");
        }
        String type = request.getEvalType() == null ? "RAG" : request.getEvalType().trim().toUpperCase();
        if (!"CV".equals(type) && !"RAG".equals(type) && !"SFT".equals(type)) {
            throw new BizException("评测类型仅支持 CV / RAG / SFT");
        }
        if (request.getReleaseId() != null && releaseDao.selectById(request.getReleaseId()) == null) {
            throw new BizException("关联的发布物不存在");
        }
        String code = isBlank(request.getEvalCode()) ? CodeUtil.next("EVAL") : request.getEvalCode().trim();
        if (evalDao.countByCode(code) > 0) {
            throw new BizException("评测集编码已存在：" + code);
        }
        AnEvalSet evalSet = new AnEvalSet();
        evalSet.setReleaseId(request.getReleaseId());
        evalSet.setEvalCode(code);
        evalSet.setEvalName(request.getEvalName().trim());
        evalSet.setEvalType(type);
        evalSet.setMetricJson(request.getMetricJson());
        evalSet.setStatus("DRAFT");
        evalSet.setCreateBy(RequestContext.currentOperator());
        evalSet.setRemark(request.getRemark());
        evalDao.insertSet(evalSet);

        logService.record("EVAL", "CREATE", "EVAL_SET", evalSet.getId(), type + " / " + evalSet.getEvalName());
        return evalDao.selectById(evalSet.getId());
    }

    @Transactional(rollbackFor = Exception.class)
    public int addCases(Long evalSetId, List<EvalCaseRequest> requests) {
        AnEvalSet evalSet = require(evalSetId);
        if (!"DRAFT".equals(evalSet.getStatus())) {
            throw new BizException("只有 DRAFT 评测集可以追加用例");
        }
        if (requests == null || requests.isEmpty()) {
            throw new BizException("用例不能为空");
        }
        int added = 0;
        for (EvalCaseRequest request : requests) {
            if (request == null || (isBlank(request.getQuestion()) && isBlank(request.getGroundTruth()))) {
                continue;
            }
            AnEvalCase evalCase = new AnEvalCase();
            evalCase.setEvalSetId(evalSetId);
            evalCase.setDatasetItemId(request.getDatasetItemId());
            evalCase.setQuestion(request.getQuestion());
            evalCase.setGroundTruth(request.getGroundTruth());
            evalCase.setTags(request.getTags());
            evalCase.setDifficulty(request.getDifficulty());
            evalDao.insertCase(evalCase);
            added++;
        }
        if (added == 0) {
            throw new BizException("没有有效用例：问题与标准答案至少填一项");
        }
        logService.record("EVAL", "ADD_CASE", "EVAL_SET", evalSetId, "新增 " + added + " 条");
        return added;
    }

    @Transactional(rollbackFor = Exception.class)
    public void publish(Long id) {
        AnEvalSet evalSet = require(id);
        if (!"DRAFT".equals(evalSet.getStatus())) {
            throw new BizException("只有 DRAFT 评测集可以发布");
        }
        if (evalDao.countCases(id) == 0) {
            throw new BizException("评测集没有用例，不能发布");
        }
        evalDao.updateStatus(id, "PUBLISHED", RequestContext.currentOperator());
        logService.record("EVAL", "PUBLISH", "EVAL_SET", id, evalSet.getEvalName());
    }

    @Transactional(rollbackFor = Exception.class)
    public void offline(Long id) {
        AnEvalSet evalSet = require(id);
        if (!"PUBLISHED".equals(evalSet.getStatus())) {
            throw new BizException("只有 PUBLISHED 评测集可以下线");
        }
        evalDao.updateStatus(id, "OFFLINE", RequestContext.currentOperator());
        logService.record("EVAL", "OFFLINE", "EVAL_SET", id, evalSet.getEvalName());
    }

    // ---------------------------------------------------------------

    private AnEvalSet require(Long id) {
        AnEvalSet evalSet = evalDao.selectById(id);
        if (evalSet == null) {
            throw new BizException("评测集不存在");
        }
        return evalSet;
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}
