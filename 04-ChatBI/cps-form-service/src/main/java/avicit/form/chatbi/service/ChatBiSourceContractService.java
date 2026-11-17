package avicit.form.chatbi.service;

import avicit.form.chatbi.common.ChatBiUser;
import avicit.form.chatbi.dao.ChatBiMetricCardDao;
import avicit.form.chatbi.dao.ChatBiSemMetricDao;
import avicit.form.chatbi.dao.ChatBiSourceContractDao;
import avicit.form.chatbi.entity.ChatBiSemMetric;
import avicit.form.chatbi.entity.ChatBiSourceContract;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** 数据源契约：API/SQL 模板的能力声明、校验和 Canonical Dataset。 */
@Service
public class ChatBiSourceContractService {

    private final ChatBiSourceContractDao dao;
    private final ChatBiSemMetricDao metricDao;
    private final ChatBiMetricCardDao cardDao;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public ChatBiSourceContractService(ChatBiSourceContractDao dao,
                                       ChatBiSemMetricDao metricDao,
                                       ChatBiMetricCardDao cardDao) {
        this.dao = dao;
        this.metricDao = metricDao;
        this.cardDao = cardDao;
    }

    public List<ChatBiSourceContract> list(String sourceType) {
        return dao.findAll(sourceType == null ? null : sourceType.toUpperCase(Locale.ROOT));
    }

    public ChatBiSourceContract get(Long id) {
        ChatBiSourceContract contract = dao.findById(id);
        if (contract == null) {
            throw new IllegalArgumentException("契约不存在: " + id);
        }
        return contract;
    }

    public ChatBiSourceContract save(ChatBiSourceContract input, ChatBiUser user) {
        if (input == null) {
            throw new IllegalArgumentException("契约不能为空");
        }
        normalize(input);
        ChatBiSourceContract existing = dao.findByRef(input.getSourceType(), input.getSourceRef());
        if (input.getId() != null && input.getId() > 0) {
            if (dao.update(input) == 0) {
                throw new IllegalArgumentException("契约不存在或无权修改");
            }
            return dao.findById(input.getId());
        }
        if (existing != null) {
            throw new IllegalArgumentException("该数据源契约已存在: "
                    + input.getSourceType() + "/" + input.getSourceRef());
        }
        input.setCreatedBy(user == null ? null : user.getUserId());
        dao.insert(input);
        return dao.findById(input.getId());
    }

    public void delete(Long id) {
        dao.delete(id);
    }

    /** 从现有指标同步契约；已有契约只补充缺失字段，不覆盖人工维护内容。 */
    public Map<String, Object> syncFromMetrics(ChatBiUser user) {
        int inserted = 0;
        int updated = 0;
        for (ChatBiSemMetric metric : metricDao.findAll()) {
            if (metric == null || metric.getMetricCode() == null) {
                continue;
            }
            String type = "SQL".equalsIgnoreCase(metric.getSource()) ? "SQL" : "API";
            ChatBiSourceContract contract = dao.findByRef(type, metric.getMetricCode());
            boolean isNew = contract == null;
            if (isNew) {
                contract = new ChatBiSourceContract();
                contract.setSourceType(type);
                contract.setSourceRef(metric.getMetricCode());
                contract.setCreatedBy(user == null ? null : user.getUserId());
            }
            if (isBlank(contract.getSourceName())) {
                contract.setSourceName(metric.getMetricName());
            }
            if ("API".equals(type)) {
                if (isBlank(contract.getEndpoint())) {
                    contract.setEndpoint(metric.getEndpoint());
                }
                if (isBlank(contract.getParamSchema())) {
                    contract.setParamSchema(paramSchema(metric.getEndpoint()));
                }
            } else {
                if (isBlank(contract.getDatasource())) {
                    contract.setDatasource(metric.getDatasource());
                }
                if (isBlank(contract.getTemplateSql())) {
                    contract.setTemplateSql(metric.getExpr());
                }
            }
            if (isBlank(contract.getResponseSchema())) {
                contract.setResponseSchema(responseSchema(metric.getMetricCode()));
            }
            if (isBlank(contract.getDimensionsJson())) {
                contract.setDimensionsJson(dimensions(metric.getDimensions()));
            }
            if (isBlank(contract.getTimeField())) {
                contract.setTimeField(metric.getTimeField());
            }
            if (isBlank(contract.getGrain())) {
                contract.setGrain(metric.getGranularity());
            }
            if (isBlank(contract.getFreshness())) {
                contract.setFreshness(metric.getFreshness());
            }
            if (isBlank(contract.getOwner())) {
                contract.setOwner(isBlank(metric.getDataOwner()) ? "UNASSIGNED" : metric.getDataOwner());
            }
            if (contract.getMaxRows() == null) {
                contract.setMaxRows(5000);
            }
            if (contract.getTimeoutMs() == null) {
                contract.setTimeoutMs(15000);
            }
            if (isBlank(contract.getVersion())) {
                contract.setVersion("v1");
            }
            if (isBlank(contract.getStatus())) {
                contract.setStatus("DRAFT");
            }
            if (isNew) {
                dao.insert(contract);
                inserted++;
            } else {
                dao.update(contract);
                updated++;
            }
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("inserted", inserted);
        result.put("updated", updated);
        result.put("total", inserted + updated);
        return result;
    }

    public Map<String, Object> validate(Long id) {
        ChatBiSourceContract contract = get(id);
        List<String> errors = validateFields(contract);
        boolean valid = errors.isEmpty();
        contract.setStatus(valid ? "VALID" : "INVALID");
        contract.setValidateMessage(valid ? "校验通过" : String.join("；", errors));
        dao.update(contract);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("valid", valid);
        result.put("status", contract.getStatus());
        result.put("errors", errors);
        result.put("contract", dao.findById(id));
        return result;
    }

    public Map<String, Object> dataset(Long id) {
        ChatBiSourceContract contract = get(id);
        List<String> errors = validateFields(contract);
        if (!errors.isEmpty()) {
            throw new IllegalArgumentException("契约未通过校验: " + String.join("；", errors));
        }
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("datasetId", contract.getSourceType() + ":" + contract.getSourceRef());
        data.put("sourceType", contract.getSourceType());
        data.put("sourceRef", contract.getSourceRef());
        data.put("name", contract.getSourceName());
        data.put("columns", parseArray(contract.getResponseSchema()));
        data.put("dimensions", parseArray(contract.getDimensionsJson()));
        data.put("timeField", contract.getTimeField());
        data.put("grain", contract.getGrain());
        data.put("freshness", contract.getFreshness());
        data.put("maxRows", contract.getMaxRows());
        data.put("timeoutMs", contract.getTimeoutMs());
        Map<String, Object> capabilities = new LinkedHashMap<>();
        capabilities.put("filter", true);
        capabilities.put("groupBy", true);
        capabilities.put("orderBy", true);
        capabilities.put("limit", true);
        capabilities.put("maxRows", contract.getMaxRows());
        data.put("capabilities", capabilities);
        return data;
    }

    private List<String> validateFields(ChatBiSourceContract c) {
        List<String> errors = new ArrayList<>();
        if (c == null) {
            errors.add("契约不能为空");
            return errors;
        }
        String type = c.getSourceType();
        if (!"API".equalsIgnoreCase(type) && !"SQL".equalsIgnoreCase(type)) {
            errors.add("SOURCE_TYPE 只能是 API/SQL");
        }
        if (isBlank(c.getSourceRef())) {
            errors.add("SOURCE_REF 不能为空");
        }
        if ("API".equalsIgnoreCase(type)) {
            if (isBlank(c.getEndpoint())) {
                errors.add("API ENDPOINT 不能为空");
            } else {
                try {
                    URI uri = URI.create(c.getEndpoint());
                    if (uri.getScheme() == null
                            || (!"http".equalsIgnoreCase(uri.getScheme())
                            && !"https".equalsIgnoreCase(uri.getScheme()))) {
                        errors.add("API ENDPOINT 必须是 http/https");
                    }
                } catch (Exception e) {
                    errors.add("API ENDPOINT 格式不合法");
                }
            }
        }
        if ("SQL".equalsIgnoreCase(type)) {
            try {
                ChatBiSqlGuard.validate(c.getTemplateSql());
            } catch (Exception e) {
                errors.add("SQL 模板校验失败: " + e.getMessage());
            }
        }
        if (!isJsonArrayOrObject(c.getResponseSchema())) {
            errors.add("RESPONSE_SCHEMA 必须是 JSON 数组或对象");
        }
        if (c.getMaxRows() == null || c.getMaxRows() <= 0 || c.getMaxRows() > 100000) {
            errors.add("MAX_ROWS 必须在 1~100000");
        }
        if (c.getTimeoutMs() == null || c.getTimeoutMs() < 1000 || c.getTimeoutMs() > 120000) {
            errors.add("TIMEOUT_MS 必须在 1000~120000");
        }
        return errors;
    }

    private void normalize(ChatBiSourceContract c) {
        c.setSourceType(c.getSourceType() == null ? null
                : c.getSourceType().trim().toUpperCase(Locale.ROOT));
        c.setSourceRef(trim(c.getSourceRef()));
        c.setSourceName(trim(c.getSourceName()));
        c.setEndpoint(trim(c.getEndpoint()));
        c.setDatasource(trim(c.getDatasource()));
        c.setTimeField(trim(c.getTimeField()));
        c.setGrain(trim(c.getGrain()));
        c.setFreshness(trim(c.getFreshness()));
        c.setOwner(trim(c.getOwner()));
        c.setVersion(isBlank(c.getVersion()) ? "v1" : c.getVersion().trim());
        c.setStatus(isBlank(c.getStatus()) ? "DRAFT" : c.getStatus().trim().toUpperCase(Locale.ROOT));
        c.setMaxRows(c.getMaxRows() == null ? 5000 : c.getMaxRows());
        c.setTimeoutMs(c.getTimeoutMs() == null ? 15000 : c.getTimeoutMs());
        if (isBlank(c.getParamSchema())) {
            c.setParamSchema("{}");
        }
        if (isBlank(c.getDimensionsJson())) {
            c.setDimensionsJson("[]");
        }
        if (isBlank(c.getResponseSchema())) {
            c.setResponseSchema("[]");
        }
    }

    private String responseSchema(String metricCode) {
        List<Map<String, Object>> columns = new ArrayList<>();
        for (Map<String, Object> row : cardDao.findFieldsByMetric(metricCode)) {
            Map<String, Object> col = new LinkedHashMap<>();
            col.put("name", row.get("fieldName"));
            col.put("type", row.get("fieldType"));
            col.put("role", row.get("role"));
            col.put("unit", row.get("unit"));
            columns.add(col);
        }
        try {
            return objectMapper.writeValueAsString(columns);
        } catch (Exception e) {
            return "[]";
        }
    }

    private String dimensions(String raw) {
        List<Map<String, Object>> dimensions = new ArrayList<>();
        if (raw != null) {
            for (String part : raw.split(",")) {
                String value = part.trim();
                if (value.isEmpty()) {
                    continue;
                }
                Map<String, Object> d = new LinkedHashMap<>();
                String[] pair = value.split(":", 2);
                d.put("name", pair[0].trim());
                d.put("role", pair.length > 1 ? pair[1].trim() : "DIMENSION");
                dimensions.add(d);
            }
        }
        try {
            return objectMapper.writeValueAsString(dimensions);
        } catch (Exception e) {
            return "[]";
        }
    }

    private String paramSchema(String endpoint) {
        Map<String, Object> params = new LinkedHashMap<>();
        if (endpoint != null && endpoint.contains("{month}")) {
            Map<String, Object> month = new LinkedHashMap<>();
            month.put("type", "string");
            month.put("required", true);
            params.put("month", month);
        }
        try {
            return objectMapper.writeValueAsString(params);
        } catch (Exception e) {
            return "{}";
        }
    }

    private List<Object> parseArray(String json) {
        if (isBlank(json)) {
            return new ArrayList<>();
        }
        try {
            JsonNode node = objectMapper.readTree(json);
            if (node.isArray()) {
                List<Object> out = new ArrayList<>();
                node.forEach(n -> out.add(objectMapper.convertValue(n, Map.class)));
                return out;
            }
            List<Object> out = new ArrayList<>();
            out.add(objectMapper.convertValue(node, Map.class));
            return out;
        } catch (Exception e) {
            return new ArrayList<>();
        }
    }

    private boolean isJsonArrayOrObject(String json) {
        if (isBlank(json)) {
            return false;
        }
        try {
            JsonNode node = objectMapper.readTree(json);
            return node.isArray() || node.isObject();
        } catch (Exception e) {
            return false;
        }
    }

    private static String trim(String value) {
        return value == null ? null : value.trim();
    }

    private static boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}
