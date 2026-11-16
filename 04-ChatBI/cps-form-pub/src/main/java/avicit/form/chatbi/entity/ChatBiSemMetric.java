package avicit.form.chatbi.entity;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 语义层指标字典。
 * SOURCE=API 时 ENDPOINT 为指标平台接口（{month} 为月份占位符）。
 * 其余契约字段（DIMENSIONS/TIME_FIELD/...）沿用扁平字符串存储，解析方法见文末。
 */
public class ChatBiSemMetric {

    private String metricName;
    private String metricCode;
    private String synonyms;
    private String source;
    private String expr;
    /** SQL 来源使用的数据源（lcqd/dg/rs），API 来源为空。 */
    private String datasource;
    private String endpoint;
    private String domain;
    private String unit;
    private String sampleQuestions;
    private String columnMapping;
    private String description;

    private String dimensions;
    private String timeField;
    private String granularity;
    private String filters;
    private String paramMapping;
    private String resultRoles;
    private String defaults;
    private String freshness;
    private String dataOwner;

    private String createBy;
    private String createTime;
    private String updateBy;
    private String updateTime;

    /** 提交审批时的变更说明（非表字段）。 */
    private String changeSummary;

    public String getMetricName() { return metricName; }
    public void setMetricName(String metricName) { this.metricName = metricName; }

    public String getMetricCode() { return metricCode; }
    public void setMetricCode(String metricCode) { this.metricCode = metricCode; }

    public String getSynonyms() { return synonyms; }
    public void setSynonyms(String synonyms) { this.synonyms = synonyms; }

    public String getSource() { return source; }
    public void setSource(String source) { this.source = source; }

    public String getExpr() { return expr; }
    public void setExpr(String expr) { this.expr = expr; }

    public String getDatasource() { return datasource; }
    public void setDatasource(String datasource) { this.datasource = datasource; }

    public String getEndpoint() { return endpoint; }
    public void setEndpoint(String endpoint) { this.endpoint = endpoint; }

    public String getDomain() { return domain; }
    public void setDomain(String domain) { this.domain = domain; }

    public String getUnit() { return unit; }
    public void setUnit(String unit) { this.unit = unit; }

    public String getSampleQuestions() { return sampleQuestions; }
    public void setSampleQuestions(String sampleQuestions) { this.sampleQuestions = sampleQuestions; }

    public String getColumnMapping() { return columnMapping; }
    public void setColumnMapping(String columnMapping) { this.columnMapping = columnMapping; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getDimensions() { return dimensions; }
    public void setDimensions(String dimensions) { this.dimensions = dimensions; }

    public String getTimeField() { return timeField; }
    public void setTimeField(String timeField) { this.timeField = timeField; }

    public String getGranularity() { return granularity; }
    public void setGranularity(String granularity) { this.granularity = granularity; }

    public String getFilters() { return filters; }
    public void setFilters(String filters) { this.filters = filters; }

    public String getParamMapping() { return paramMapping; }
    public void setParamMapping(String paramMapping) { this.paramMapping = paramMapping; }

    public String getResultRoles() { return resultRoles; }
    public void setResultRoles(String resultRoles) { this.resultRoles = resultRoles; }

    public String getDefaults() { return defaults; }
    public void setDefaults(String defaults) { this.defaults = defaults; }

    public String getFreshness() { return freshness; }
    public void setFreshness(String freshness) { this.freshness = freshness; }

    public String getDataOwner() { return dataOwner; }
    public void setDataOwner(String dataOwner) { this.dataOwner = dataOwner; }

    public String getCreateBy() { return createBy; }
    public void setCreateBy(String createBy) { this.createBy = createBy; }

    public String getCreateTime() { return createTime; }
    public void setCreateTime(String createTime) { this.createTime = createTime; }

    public String getUpdateBy() { return updateBy; }
    public void setUpdateBy(String updateBy) { this.updateBy = updateBy; }

    public String getUpdateTime() { return updateTime; }
    public void setUpdateTime(String updateTime) { this.updateTime = updateTime; }

    public String getChangeSummary() { return changeSummary; }
    public void setChangeSummary(String changeSummary) { this.changeSummary = changeSummary; }

    /** 同义词列表（中英文逗号/顿号/分号/换行分隔） */
    public List<String> synonymsList() { return splitTerms(synonyms); }

    /** 典型问法列表 */
    public List<String> sampleQuestionsList() { return splitTerms(sampleQuestions); }

    public static List<String> splitTerms(String raw) {
        List<String> list = new ArrayList<>();
        if (raw == null) {
            return list;
        }
        for (String part : raw.split("[,，、;；\\n\\r]")) {
            String v = part.trim();
            if (!v.isEmpty()) {
                list.add(v);
            }
        }
        return list;
    }

    public Map<String, String> dimensionsMap() { return parsePairs(dimensions); }
    public Map<String, String> resultRolesMap() { return parsePairs(resultRoles); }
    public Map<String, String> paramMappingMap() { return parsePairs(paramMapping); }
    public Map<String, String> defaultsMap() { return parsePairs(defaults); }

    public List<String> granularityList() { return splitTerms(granularity); }

    public List<String> filtersList() {
        List<String> list = new ArrayList<>();
        if (filters == null) {
            return list;
        }
        for (String part : filters.split("[;；\\n\\r]")) {
            String v = part.trim();
            if (!v.isEmpty()) {
                list.add(v);
            }
        }
        return list;
    }

    /** 解析 "键:值" 扁平配置；键值分隔依次尝试中文冒号、英文冒号、等号。 */
    public static Map<String, String> parsePairs(String raw) {
        Map<String, String> map = new LinkedHashMap<>();
        if (raw == null) {
            return map;
        }
        for (String item : raw.split("[,，、;；\\n\\r]")) {
            String entry = item.trim();
            if (entry.isEmpty()) {
                continue;
            }
            int idx = -1;
            for (String sep : Arrays.asList("：", ":", "=")) {
                int i = entry.indexOf(sep);
                if (i >= 0 && (idx < 0 || i < idx)) {
                    idx = i;
                }
            }
            if (idx <= 0) {
                continue;
            }
            String key = entry.substring(0, idx).trim();
            String value = entry.substring(idx + 1).trim();
            if (!key.isEmpty()) {
                map.put(key, value);
            }
        }
        return map;
    }
}
