package avicit.form.annotation.service;

import com.baomidou.dynamic.datasource.annotation.DS;

import avicit.form.annotation.common.BizException;
import avicit.form.annotation.common.CodeUtil;
import avicit.form.annotation.common.RequestContext;
import avicit.form.annotation.dao.EvalDao;
import avicit.form.annotation.dao.EvalRunDao;
import avicit.form.annotation.dto.EvalPredictRequest;
import avicit.form.annotation.dto.EvalRunRequest;
import avicit.form.annotation.entity.AnEvalCase;
import avicit.form.annotation.entity.AnEvalResult;
import avicit.form.annotation.entity.AnEvalRun;
import avicit.form.annotation.entity.AnEvalSet;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** 评测运行：提交逐用例结果并生成通过率报告。 */
@DS("lcqd")
@Service("anevalRunService")
public class EvalRunService {

    @Autowired
    private EvalRunDao evalRunDao;

    @Autowired
    private EvalDao evalDao;

    @Autowired
    private LogService logService;

    public List<AnEvalRun> list(Long evalSetId) {
        return evalRunDao.selectRuns(evalSetId);
    }

    public Map<String, Object> detail(Long runId) {
        return report(runId);
    }

    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> create(Long evalSetId, EvalRunRequest request) {
        AnEvalSet evalSet = evalDao.selectById(evalSetId);
        if (evalSet == null) {
            throw new BizException("评测集不存在");
        }
        if (request == null || request.getResults() == null || request.getResults().isEmpty()) {
            throw new BizException("请至少登记一条用例结果");
        }
        List<AnEvalCase> cases = evalDao.selectCases(evalSetId);
        Map<Long, AnEvalCase> caseMap = new LinkedHashMap<Long, AnEvalCase>();
        for (AnEvalCase c : cases) {
            caseMap.put(c.getId(), c);
        }

        AnEvalRun run = new AnEvalRun();
        run.setEvalSetId(evalSetId);
        run.setRunCode(CodeUtil.next("RUN"));
        run.setRunName(isBlank(request.getRunName())
                ? run.getRunCode() : request.getRunName().trim());
        run.setModelName(request.getModelName());
        run.setStatus("COMPLETED");
        run.setCreateBy(RequestContext.currentOperator());
        run.setRemark(request.getRemark());
        evalRunDao.insertRun(run);

        int total = 0;
        int passed = 0;
        BigDecimal scoreSum = BigDecimal.ZERO;
        int scoreCount = 0;
        Set<Long> seen = new LinkedHashSet<Long>();
        for (EvalRunRequest.Item item : request.getResults()) {
            if (item == null || item.getCaseId() == null) {
                continue;
            }
            if (!caseMap.containsKey(item.getCaseId())) {
                throw new BizException("用例不属于该评测集：" + item.getCaseId());
            }
            if (!seen.add(item.getCaseId())) {
                throw new BizException("用例重复提交：" + item.getCaseId());
            }
            boolean ok = Boolean.TRUE.equals(item.getPassed());
            AnEvalResult result = new AnEvalResult();
            result.setRunId(run.getId());
            result.setEvalSetId(evalSetId);
            result.setCaseId(item.getCaseId());
            result.setPassed(ok ? "1" : "0");
            result.setScore(item.getScore());
            result.setRemark(item.getRemark());
            evalRunDao.insertResult(result);
            total++;
            if (ok) {
                passed++;
            }
            if (item.getScore() != null) {
                scoreSum = scoreSum.add(item.getScore());
                scoreCount++;
            }
        }
        if (total == 0) {
            throw new BizException("没有有效的用例结果");
        }

        run.setTotalCases(total);
        run.setPassedCases(passed);
        run.setPassRate(percent(passed, total));
        run.setAvgScore(scoreCount == 0 ? BigDecimal.ZERO
                : scoreSum.divide(new BigDecimal(scoreCount), 2, RoundingMode.HALF_UP));
        evalRunDao.updateSummary(run);

        logService.record("EVAL", "RUN", "EVAL_SET", evalSetId,
                run.getRunCode() + " / " + run.getModelName() + " / " + run.getPassRate() + "%");
        return report(run.getId());
    }

    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> autoRun(Long evalSetId, EvalPredictRequest request) {
        AnEvalSet evalSet = evalDao.selectById(evalSetId);
        if (evalSet == null) {
            throw new BizException("评测集不存在");
        }
        if (request == null || request.getPredictions() == null || request.getPredictions().isEmpty()) {
            throw new BizException("请至少提交一条预测答案");
        }
        List<AnEvalCase> cases = evalDao.selectCases(evalSetId);
        Map<Long, AnEvalCase> caseMap = new LinkedHashMap<Long, AnEvalCase>();
        for (AnEvalCase c : cases) {
            caseMap.put(c.getId(), c);
        }

        AnEvalRun run = new AnEvalRun();
        run.setEvalSetId(evalSetId);
        run.setRunCode(CodeUtil.next("RUN"));
        run.setRunName(isBlank(request.getRunName()) ? run.getRunCode() : request.getRunName().trim());
        run.setModelName(request.getModelName());
        run.setStatus("COMPLETED");
        run.setCreateBy(RequestContext.currentOperator());
        run.setRemark(request.getRemark());
        evalRunDao.insertRun(run);

        int total = 0;
        int passed = 0;
        BigDecimal scoreSum = BigDecimal.ZERO;
        Set<Long> seen = new LinkedHashSet<Long>();
        for (EvalPredictRequest.Item item : request.getPredictions()) {
            if (item == null || item.getCaseId() == null) {
                continue;
            }
            AnEvalCase evalCase = caseMap.get(item.getCaseId());
            if (evalCase == null) {
                throw new BizException("用例不属于该评测集：" + item.getCaseId());
            }
            if (!seen.add(item.getCaseId())) {
                throw new BizException("用例重复提交：" + item.getCaseId());
            }
            String answer = normalize(item.getAnswer());
            String gold = normalize(evalCase.getGroundTruth());
            boolean exact = !gold.isEmpty() && gold.equals(answer);
            double f1 = charF1(answer, gold);
            boolean ok = exact || f1 >= 0.8;
            BigDecimal score = exact ? new BigDecimal("100")
                    : BigDecimal.valueOf(f1 * 100).setScale(2, RoundingMode.HALF_UP);

            AnEvalResult result = new AnEvalResult();
            result.setRunId(run.getId());
            result.setEvalSetId(evalSetId);
            result.setCaseId(item.getCaseId());
            result.setPassed(ok ? "1" : "0");
            result.setScore(score);
            result.setRemark((exact ? "exact" : (ok ? "f1-pass" : "mismatch")) + " f1=" + f1);
            evalRunDao.insertResult(result);

            total++;
            if (ok) {
                passed++;
            }
            scoreSum = scoreSum.add(score);
        }
        if (total == 0) {
            throw new BizException("没有有效的预测结果");
        }

        run.setTotalCases(total);
        run.setPassedCases(passed);
        run.setPassRate(percent(passed, total));
        run.setAvgScore(scoreSum.divide(new BigDecimal(total), 2, RoundingMode.HALF_UP));
        evalRunDao.updateSummary(run);

        logService.record("EVAL", "AUTO_RUN", "EVAL_SET", evalSetId,
                run.getRunCode() + " / " + run.getModelName() + " / " + run.getPassRate() + "%");
        return report(run.getId());
    }

    @Transactional(rollbackFor = Exception.class)
    public void delete(Long runId) {
        AnEvalRun run = evalRunDao.selectById(runId);
        if (run == null) {
            throw new BizException("评测运行不存在");
        }
        evalRunDao.deleteResults(runId);
        int affected = evalRunDao.deleteRun(runId);
        if (affected == 0) {
            throw new BizException("删除失败，评测运行状态已变化");
        }
        logService.record("EVAL", "DELETE_RUN", "EVAL_RUN", runId, run.getRunCode());
    }

    public Map<String, Object> report(Long runId) {
        AnEvalRun run = evalRunDao.selectById(runId);
        if (run == null) {
            throw new BizException("评测运行不存在");
        }
        List<AnEvalResult> results = evalRunDao.selectResults(runId);
        List<AnEvalCase> cases = evalDao.selectCases(run.getEvalSetId());
        Map<Long, AnEvalCase> caseMap = new LinkedHashMap<Long, AnEvalCase>();
        for (AnEvalCase c : cases) {
            caseMap.put(c.getId(), c);
        }

        int total = results.size();
        int passed = 0;
        Map<String, int[]> byDifficulty = new LinkedHashMap<String, int[]>();
        Map<String, int[]> byTag = new LinkedHashMap<String, int[]>();
        List<Map<String, Object>> resultRows = new ArrayList<Map<String, Object>>();

        for (AnEvalResult result : results) {
            AnEvalCase evalCase = caseMap.get(result.getCaseId());
            boolean ok = "1".equals(result.getPassed());
            if (ok) {
                passed++;
            }
            String difficulty = evalCase == null || isBlank(evalCase.getDifficulty())
                    ? "未标注" : evalCase.getDifficulty();
            accumulate(byDifficulty, difficulty, ok);

            String tags = evalCase == null ? null : evalCase.getTags();
            if (isBlank(tags)) {
                accumulate(byTag, "未打标签", ok);
            } else {
                String[] parts = tags.split("[,，|、]");
                for (String tag : parts) {
                    String key = tag.trim();
                    if (!key.isEmpty()) {
                        accumulate(byTag, key, ok);
                    }
                }
            }

            Map<String, Object> row = new LinkedHashMap<String, Object>();
            row.put("caseId", result.getCaseId());
            row.put("question", evalCase == null ? null : evalCase.getQuestion());
            row.put("groundTruth", evalCase == null ? null : evalCase.getGroundTruth());
            row.put("difficulty", evalCase == null ? null : evalCase.getDifficulty());
            row.put("tags", evalCase == null ? null : evalCase.getTags());
            row.put("passed", ok);
            row.put("score", result.getScore());
            row.put("remark", result.getRemark());
            resultRows.add(row);
        }

        Map<String, Object> summary = new LinkedHashMap<String, Object>();
        summary.put("totalCases", total);
        summary.put("passedCases", passed);
        summary.put("passRate", percent(passed, total));
        summary.put("avgScore", run.getAvgScore());

        Map<String, Object> report = new LinkedHashMap<String, Object>();
        report.put("run", run);
        report.put("summary", summary);
        report.put("byDifficulty", rows(byDifficulty));
        report.put("byTag", rows(byTag));
        report.put("results", resultRows);
        return report;
    }

    // ---------------------------------------------------------------

    private void accumulate(Map<String, int[]> map, String key, boolean passed) {
        int[] stat = map.get(key);
        if (stat == null) {
            stat = new int[]{0, 0};
            map.put(key, stat);
        }
        stat[0]++;
        if (passed) {
            stat[1]++;
        }
    }

    private List<Map<String, Object>> rows(Map<String, int[]> map) {
        List<Map<String, Object>> rows = new ArrayList<Map<String, Object>>();
        for (Map.Entry<String, int[]> entry : map.entrySet()) {
            int total = entry.getValue()[0];
            int passed = entry.getValue()[1];
            Map<String, Object> row = new LinkedHashMap<String, Object>();
            row.put("key", entry.getKey());
            row.put("total", total);
            row.put("passed", passed);
            row.put("passRate", percent(passed, total));
            rows.add(row);
        }
        return rows;
    }

    private BigDecimal percent(int passed, int total) {
        if (total <= 0) {
            return BigDecimal.ZERO;
        }
        return new BigDecimal(passed * 100.0 / total)
                .setScale(2, RoundingMode.HALF_UP);
    }

    private String normalize(String value) {
        return EvalScoreUtil.normalize(value);
    }

    private double charF1(String answer, String gold) {
        return EvalScoreUtil.f1(answer, gold);
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}
