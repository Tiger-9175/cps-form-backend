package avicit.form.chatbinext.service;

import avicit.form.chatbinext.dto.AskResponse;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 规则基线 vs LLM 结果集比对。 */
@Service("chatBiNextBenchmarkCompareService")
public class BenchmarkCompareService {

    private final AskService askService;

    public BenchmarkCompareService(AskService askService) {
        this.askService = askService;
    }

    public Map<String, Object> compare(String baseQuestion, String variantQuestion) {
        AskResponse baseline = askService.ask(baseQuestion, "rule");
        AskResponse candidate = askService.ask(variantQuestion, "llm");
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("baseQuestion", baseQuestion);
        result.put("variantQuestion", variantQuestion);
        result.put("baseline", summary(baseline));
        result.put("candidate", summary(candidate));
        if (!baseline.isSuccess() || !candidate.isSuccess()) {
            result.put("equal", false);
            result.put("reason", !baseline.isSuccess()
                    ? "baseline failed: " + baseline.getError()
                    : "candidate failed: " + candidate.getError());
            return result;
        }
        List<String> baseSet = rows(baseline);
        List<String> candidateSet = rows(candidate);
        boolean equal = baseSet.equals(candidateSet);
        result.put("equal", equal);
        result.put("baselineRows", baseSet.size());
        result.put("candidateRows", candidateSet.size());
        if (!equal) {
            result.put("reason", "结果集不一致");
            List<String> onlyBase = new ArrayList<>(baseSet);
            onlyBase.removeAll(candidateSet);
            List<String> onlyCandidate = new ArrayList<>(candidateSet);
            onlyCandidate.removeAll(baseSet);
            result.put("onlyBaseline", onlyBase.subList(0, Math.min(5, onlyBase.size())));
            result.put("onlyCandidate", onlyCandidate.subList(0, Math.min(5, onlyCandidate.size())));
        }
        return result;
    }

    private List<String> rows(AskResponse response) {
        List<String> rows = new ArrayList<>();
        if (response.getRows() != null) {
            for (List<Object> row : response.getRows()) {
                List<String> values = new ArrayList<>();
                for (Object value : row) {
                    values.add(value == null ? "" : String.valueOf(value).trim());
                }
                rows.add(String.join("|", values));
            }
        }
        Collections.sort(rows);
        return rows;
    }

    private Map<String, Object> summary(AskResponse response) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("success", response.isSuccess());
        data.put("engine", response.getEngine());
        data.put("rowCount", response.getRowCount());
        data.put("elapsedMs", response.getElapsedMs());
        data.put("sql", response.getSql());
        data.put("error", response.getError());
        return data;
    }
}
