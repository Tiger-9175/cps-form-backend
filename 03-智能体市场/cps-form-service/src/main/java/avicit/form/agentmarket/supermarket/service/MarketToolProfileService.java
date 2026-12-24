package avicit.form.agentmarket.supermarket.service;

import avicit.form.agentmarket.dto.MarketToolSettings;
import avicit.form.agentmarket.supermarket.config.AgentMarketProperties;
import avicit.form.agentmarket.supermarket.config.AgentMarketProperties.Capacity;
import avicit.platform6.core.exception.BusinessException;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class MarketToolProfileService {

    private final AgentMarketProperties properties;
    private final ObjectMapper json;

    public MarketToolProfileService(AgentMarketProperties properties, ObjectMapper json) {
        this.properties = properties;
        this.json = json;
    }

    public List<String> availableModels() {
        List<String> names = properties.getCapacity().getModels().stream()
                .map(AgentMarketProperties.ModelMetric::getName)
                .collect(Collectors.toList());
        return Capacity.monitoredModels(names);
    }

    public MarketToolSettings read(String existing) {
        ObjectNode profile = profile(existing);
        MarketToolSettings result = new MarketToolSettings();
        result.setMonitorEnabled(profile.path("monitorEnabled").asBoolean(true));
        result.setNoticeEnabled(profile.path("noticeEnabled").asBoolean(true));
        result.setCapacitySlots(profile.path("capacitySlots").asInt(0));
        result.setCapacityModels(modelNames(profile));
        return result;
    }

    /** 合并目录排序和可选的运行参数，不覆盖未提交的探测、图标等配置。 */
    public String merge(String existing, MarketToolSettings changes, boolean updateSort, Integer sortNo) {
        if (changes == null && !updateSort) {
            return null;
        }
        ObjectNode profile = profile(existing);
        if (updateSort) {
            if (sortNo == null) {
                profile.remove("sortNo");
            } else {
                if (sortNo < 0 || sortNo > 999999999) {
                    throw new BusinessException("排序须为 0 至 999999999 的整数");
                }
                profile.put("sortNo", sortNo);
            }
        }
        if (changes != null) {
            applySettings(profile, changes);
        }
        String serialized = profile.toString();
        if (serialized.getBytes(StandardCharsets.UTF_8).length > 4000) {
            throw new BusinessException("智能体的运行配置过长");
        }
        return serialized;
    }

    private void applySettings(ObjectNode profile, MarketToolSettings changes) {
        if (changes.getMonitorEnabled() != null) {
            profile.put("monitorEnabled", changes.getMonitorEnabled());
        }
        if (changes.getNoticeEnabled() != null) {
            profile.put("noticeEnabled", changes.getNoticeEnabled());
        }
        Integer slots = changes.getCapacitySlots();
        if (slots != null) {
            if (slots < 0) {
                throw new BusinessException("槽位上限不能小于 0");
            }
            profile.put("capacitySlots", slots);
        }
        if (changes.getCapacityModels() != null) {
            Set<String> allowed = new LinkedHashSet<>(availableModels());
            allowed.addAll(modelNames(profile));
            Set<String> selected = new LinkedHashSet<>(changes.getCapacityModels());
            if (!allowed.containsAll(selected)) {
                throw new BusinessException("请选择已登记的监控模型");
            }
            profile.set("capacityModels", json.valueToTree(selected));
        }
    }

    private List<String> modelNames(ObjectNode profile) {
        List<String> models = new ArrayList<>();
        for (JsonNode item : profile.path("capacityModels")) {
            if (item.isTextual()) {
                models.add(item.asText());
            }
        }
        return Capacity.monitoredModels(models);
    }

    private ObjectNode profile(String value) {
        if (value == null || value.trim().isEmpty()) {
            return json.createObjectNode();
        }
        try {
            JsonNode node = json.readTree(value);
            if (node instanceof ObjectNode) {
                return (ObjectNode) node;
            }
        } catch (JsonProcessingException e) {
            throw new BusinessException("超市应用的运行配置无法读取");
        }
        throw new BusinessException("超市应用的运行配置无法读取");
    }
}
