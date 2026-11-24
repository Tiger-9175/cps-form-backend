package avicit.form.chatbi.service;

import avicit.form.chatbi.dao.ChatBiSemMetricDao;
import avicit.form.chatbi.dao.ChatBiSourceContractDao;
import avicit.form.chatbi.entity.ChatBiSemMetric;
import avicit.form.chatbi.entity.ChatBiSourceContract;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * 指标能力判断：只有来源契约可执行的指标才进入召回。
 * 无契约的存量指标保持兼容，默认允许；INVALID 契约明确排除。
 */
@Service
public class ChatBiMetricCapabilityService {

    private final ChatBiSourceContractDao contractDao;
    private final ChatBiSemMetricDao metricDao;

    public ChatBiMetricCapabilityService(ChatBiSourceContractDao contractDao,
                                         ChatBiSemMetricDao metricDao) {
        this.contractDao = contractDao;
        this.metricDao = metricDao;
    }

    public boolean isRecallable(String metricCode, String question) {
        return reason(metricCode, question) == null;
    }

    public List<ChatBiSemMetric> filter(List<ChatBiSemMetric> metrics, String question) {
        if (metrics == null || metrics.isEmpty()) {
            return new ArrayList<>();
        }
        Map<String, ChatBiSourceContract> contracts = contracts();
        List<ChatBiSemMetric> out = new ArrayList<>();
        for (ChatBiSemMetric metric : metrics) {
            if (metric != null && isRecallable(contracts.get(metric.getMetricCode()), question)) {
                out.add(metric);
            }
        }
        return out;
    }

    public List<Map<String, Object>> capabilities() {
        List<Map<String, Object>> out = new ArrayList<>();
        try {
            for (ChatBiSemMetric metric : metricDao.findAll()) {
                if (metric != null && metric.getMetricCode() != null) {
                    out.add(capability(metric.getMetricCode()));
                }
            }
        } catch (Exception ignored) {
            // 指标表不可用时返回空，不影响路由
        }
        return out;
    }

    public Map<String, Object> capability(String metricCode) {
        Map<String, ChatBiSourceContract> contracts = contracts();
        ChatBiSourceContract contract = contracts.get(metricCode);
        Map<String, Object> data = new HashMap<>();
        data.put("metricCode", metricCode);
        data.put("contractExists", contract != null);
        data.put("sourceType", contract == null ? null : contract.getSourceType());
        data.put("status", contract == null ? "LEGACY" : contract.getStatus());
        data.put("executable", isRecallable(contract, null));
        data.put("reason", reason(contract, null));
        data.put("owner", contract == null ? null : contract.getOwner());
        data.put("maxRows", contract == null ? null : contract.getMaxRows());
        data.put("timeoutMs", contract == null ? null : contract.getTimeoutMs());
        return data;
    }

    private boolean isRecallable(ChatBiSourceContract contract, String question) {
        return reason(contract, question) == null;
    }

    private String reason(String metricCode, String question) {
        return reason(contracts().get(metricCode), question);
    }

    private String reason(ChatBiSourceContract contract, String question) {
        if (contract == null) {
            return null;
        }
        String status = contract.getStatus() == null ? "" : contract.getStatus().toUpperCase(Locale.ROOT);
        if ("INVALID".equals(status)) {
            return "契约校验未通过: " + safe(contract.getValidateMessage());
        }
        if ("API".equalsIgnoreCase(contract.getSourceType())
                && isBlank(contract.getEndpoint())) {
            return "API 契约缺少 ENDPOINT";
        }
        if ("SQL".equalsIgnoreCase(contract.getSourceType())
                && isBlank(contract.getTemplateSql())) {
            return "SQL 契约缺少模板";
        }
        // 明确要求拆分维度，但契约没有维度声明时，不进入召回
        if (question != null && asksBreakdown(question)
                && !hasDimensions(contract)) {
            return "契约未声明可拆分维度";
        }
        return null;
    }

    private boolean asksBreakdown(String question) {
        String q = question == null ? "" : question;
        return q.contains("按") || q.contains("各") || q.contains("分别")
                || q.contains("分组") || q.contains("维度");
    }

    private boolean hasDimensions(ChatBiSourceContract contract) {
        String json = contract.getDimensionsJson();
        return json != null && json.trim().length() > 4;
    }

    private Map<String, ChatBiSourceContract> contracts() {
        Map<String, ChatBiSourceContract> map = new HashMap<>();
        try {
            for (ChatBiSourceContract contract : contractDao.findAll(null)) {
                if (contract != null && contract.getSourceRef() != null) {
                    map.put(contract.getSourceRef(), contract);
                }
            }
        } catch (Exception ignored) {
            // 契约表不可用时保持兼容，不阻断问答
        }
        return map;
    }

    private static boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    private static String safe(String value) {
        return value == null ? "" : value;
    }
}
