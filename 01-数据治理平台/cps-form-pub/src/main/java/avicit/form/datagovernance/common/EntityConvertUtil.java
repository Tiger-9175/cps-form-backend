package avicit.form.datagovernance.common;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Entity 与 Map 互转工具，解决 DAO 返回 Entity 但 Service 使用 Map 的场景。
 * @author datagovernance Team
 */
public final class EntityConvertUtil {

    private static final ObjectMapper OM = new ObjectMapper();

    private EntityConvertUtil() {}

    public static Map<String, Object> toMap(Object entity) {
        if (entity == null) return Collections.emptyMap();
        return OM.convertValue(entity, new TypeReference<Map<String, Object>>() {});
    }

    public static List<Map<String, Object>> toMapList(List<?> entities) {
        if (entities == null || entities.isEmpty()) return new ArrayList<>();
        return entities.stream().map(EntityConvertUtil::toMap).collect(Collectors.toList());
    }
}
