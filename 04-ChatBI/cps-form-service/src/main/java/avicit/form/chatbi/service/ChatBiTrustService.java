package avicit.form.chatbi.service;

import avicit.form.chatbi.dao.ChatBiMetricQualityDao;
import avicit.form.chatbi.dao.ChatBiMetricVersionDao;
import avicit.form.chatbi.dao.ChatBiSemMetricDao;
import avicit.form.chatbi.dao.ChatBiSourceContractDao;
import avicit.form.chatbi.dto.ChatBiAskResult;
import avicit.form.chatbi.entity.ChatBiMetricVersion;
import avicit.form.chatbi.entity.ChatBiSemMetric;
import avicit.form.chatbi.entity.ChatBiSourceContract;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** 可信回答卡片：汇总来源、契约、版本、质量、时效和解释。 */
@Service
public class ChatBiTrustService {

    private final ChatBiSemMetricDao metricDao;
    private final ChatBiSourceContractDao contractDao;
    private final ChatBiMetricQualityDao qualityDao;
    private final ChatBiMetricVersionDao versionDao;

    public ChatBiTrustService(ChatBiSemMetricDao metricDao,
                              ChatBiSourceContractDao contractDao,
                              ChatBiMetricQualityDao qualityDao,
                              ChatBiMetricVersionDao versionDao) {
        this.metricDao = metricDao;
        this.contractDao = contractDao;
        this.qualityDao = qualityDao;
        this.versionDao = versionDao;
    }

    /** 可信覆盖度：不修改业务 owner，只暴露缺口供运营补齐。 */
    public Map<String, Object> coverage() {
        List<Map<String, Object>> items = new ArrayList<>();
        int missingOwner = 0;
        int missingFreshness = 0;
        int missingContract = 0;
        int qualityFail = 0;
        int complete = 0;
        for (ChatBiSemMetric metric : metricDao.findAll()) {
            if (metric == null || isBlank(metric.getMetricCode())) {
                continue;
            }
            String code = metric.getMetricCode();
            String sourceType = "SQL".equalsIgnoreCase(metric.getSource()) ? "SQL" : "API";
            ChatBiSourceContract contract = null;
            try {
                contract = contractDao.findByRef(sourceType, code);
            } catch (Exception ignored) {
                // 保持覆盖度可返回
            }
            Map<String, Object> quality = null;
            try {
                quality = qualityDao.latest(code);
            } catch (Exception ignored) {
                // 保持覆盖度可返回
            }
            String owner = firstNonBlank(metric.getDataOwner(),
                    contract == null ? null : contract.getOwner());
            String freshness = firstNonBlank(metric.getFreshness(),
                    contract == null ? null : contract.getFreshness());
            boolean ownerMissing = isBlank(owner) || "UNASSIGNED".equalsIgnoreCase(owner);
            if (ownerMissing) {
                missingOwner++;
            }
            if (isBlank(freshness)) {
                missingFreshness++;
            }
            if (contract == null || "INVALID".equalsIgnoreCase(String.valueOf(contract.getStatus()))) {
                missingContract++;
            }
            if (quality != null && !"PASS".equalsIgnoreCase(String.valueOf(quality.get("status")))) {
                qualityFail++;
            }
            boolean itemComplete = !ownerMissing && !isBlank(freshness)
                    && contract != null
                    && !"INVALID".equalsIgnoreCase(String.valueOf(contract.getStatus()))
                    && quality != null
                    && "PASS".equalsIgnoreCase(String.valueOf(quality.get("status")));
            if (itemComplete) {
                complete++;
            }
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("metricCode", code);
            item.put("metricName", metric.getMetricName());
            item.put("owner", owner);
            item.put("freshness", freshness);
            item.put("contractStatus", contract == null ? "MISSING" : contract.getStatus());
            item.put("qualityStatus", quality == null ? "UNCHECKED" : quality.get("status"));
            item.put("complete", itemComplete);
            items.add(item);
        }
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("total", items.size());
        data.put("complete", complete);
        data.put("missingOwner", missingOwner);
        data.put("missingFreshness", missingFreshness);
        data.put("missingContract", missingContract);
        data.put("qualityFail", qualityFail);
        data.put("items", items);
        return data;
    }

    public void enrich(ChatBiAskResult result) {
        if (result == null || isBlank(result.getMetricCode())) {
            return;
        }
        Map<String, Object> trust = new LinkedHashMap<>();
        String code = result.getMetricCode();
        ChatBiSemMetric metric = metricDao.findByCode(code);
        String sourceType = metric == null ? "" : metric.getSource();
        ChatBiSourceContract contract = null;
        try {
            contract = contractDao.findByRef(
                    "SQL".equalsIgnoreCase(sourceType) ? "SQL" : "API", code);
        } catch (Exception ignored) {
            // 契约表不可用时仍返回基础可信信息
        }
        Map<String, Object> quality = null;
        try {
            quality = qualityDao.latest(code);
        } catch (Exception ignored) {
            // 质量表不可用时仍返回基础可信信息
        }
        ChatBiMetricVersion version = latestApproved(metric);
        String frozenVersion = result.getActiveMetricVersion();
        if (!isBlank(frozenVersion)) {
            trust.put("metricVersion", frozenVersion);
            trust.put("versionFrozen", true);
        } else {
            trust.put("metricVersion", version == null ? null : version.getVersionNo());
            trust.put("versionFrozen", false);
        }

        trust.put("metricCode", code);
        trust.put("metricName", result.getMetricName());
        trust.put("sourceType", isBlank(sourceType) ? "METRIC" : sourceType);
        trust.put("sourceLabel", "SQL".equalsIgnoreCase(sourceType)
                ? "受控 SQL 模板" : "指标平台 API");
        trust.put("contractStatus", contract == null ? "MISSING" : contract.getStatus());
        trust.put("owner", firstNonBlank(
                result.getDataOwner(), contract == null ? null : contract.getOwner(),
                metric == null ? null : metric.getDataOwner()));
        trust.put("freshness", firstNonBlank(
                result.getDataFreshness(), contract == null ? null : contract.getFreshness(),
                metric == null ? null : metric.getFreshness()));
        trust.put("dataAsOf", result.getDataAsOf());
        trust.put("qualityStatus", quality == null ? null : quality.get("status"));
        trust.put("qualityCheckedTime", quality == null ? null : quality.get("checkedTime"));
        trust.put("hitMode", result.getHitMode());
        trust.put("confidence", result.getConfidenceLevel());
        trust.put("endpoint", result.getApiEndpoint());
        trust.put("sourceTable", result.getSourceTable());

        List<String> warnings = new ArrayList<>();
        if (contract == null) {
            warnings.add("未登记数据源契约");
        } else if ("INVALID".equalsIgnoreCase(String.valueOf(contract.getStatus()))) {
            warnings.add("数据源契约校验未通过");
        }
        if (quality == null) {
            warnings.add("尚未执行质量检查");
        } else if (!"PASS".equalsIgnoreCase(String.valueOf(quality.get("status")))) {
            warnings.add("最近一次质量检查未通过");
        }
        if (trust.get("metricVersion") == null) {
            warnings.add("没有已审批的指标版本");
        }
        if (isBlank(trust.get("freshness") == null ? null : String.valueOf(trust.get("freshness")))) {
            warnings.add("未声明数据时效");
        }
        trust.put("warnings", warnings);

        StringBuilder explain = new StringBuilder();
        explain.append("命中指标「").append(result.getMetricName() == null ? code : result.getMetricName())
                .append("」，数据来自").append(trust.get("sourceLabel"));
        if (trust.get("metricVersion") != null) {
            explain.append("，指标版本 v").append(trust.get("metricVersion"));
        }
        if (trust.get("freshness") != null) {
            explain.append("，时效 ").append(trust.get("freshness"));
        }
        if (quality != null) {
            explain.append("，最近质量检查 ").append(quality.get("status"));
        }
        if (!warnings.isEmpty()) {
            explain.append("；注意：").append(String.join("；", warnings));
        }
        trust.put("explain", explain.toString());

        result.setTrust(trust);
    }

    private ChatBiMetricVersion latestApproved(ChatBiSemMetric metric) {
        if (metric == null || metric.getMetricName() == null) {
            return null;
        }
        try {
            ChatBiMetricVersion latest = null;
            for (ChatBiMetricVersion v : versionDao.findByMetricName(metric.getMetricName())) {
                if (v == null || !"APPROVED".equalsIgnoreCase(v.getStatus())
                        || v.getVersionNo() == null) {
                    continue;
                }
                if (latest == null || v.getVersionNo() > latest.getVersionNo()) {
                    latest = v;
                }
            }
            return latest;
        } catch (Exception e) {
            return null;
        }
    }

    private static String firstNonBlank(String... values) {
        if (values != null) {
            for (String value : values) {
                if (!isBlank(value)) {
                    return value;
                }
            }
        }
        return null;
    }

    private static boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}
