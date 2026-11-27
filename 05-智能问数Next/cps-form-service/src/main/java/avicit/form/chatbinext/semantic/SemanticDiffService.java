package avicit.form.chatbinext.semantic;

import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** 已发布模型与目标版本之间的语义差异。 */
@Service("chatBiNextSemanticDiffService")
public class SemanticDiffService {

    public Map<String, Object> diff(SemanticModel base, SemanticModel target) {
        Map<String, Object> result = new LinkedHashMap<>();
        List<Map<String, Object>> datasetChanges = new ArrayList<>();
        Set<String> baseCodes = new LinkedHashSet<>();
        for (SemanticDataset dataset : base.getDatasets()) {
            baseCodes.add(dataset.getCode());
        }
        Set<String> targetCodes = new LinkedHashSet<>();
        for (SemanticDataset dataset : target.getDatasets()) {
            targetCodes.add(dataset.getCode());
            SemanticDataset old = base.dataset(dataset.getCode());
            if (old == null) {
                datasetChanges.add(change("ADDED", dataset.getCode(), dataset.getName(), null, dataset));
            } else {
                Map<String, Object> fields = compareDataset(old, dataset);
                if (!fields.isEmpty()) {
                    datasetChanges.add(change("UPDATED", dataset.getCode(), dataset.getName(), null, fields));
                }
            }
        }
        for (String code : baseCodes) {
            if (!targetCodes.contains(code)) {
                datasetChanges.add(change("REMOVED", code, base.dataset(code).getName(), base.dataset(code), null));
            }
        }

        List<Map<String, Object>> relationChanges = new ArrayList<>();
        Map<String, SemanticRelation> baseRelations = relationMap(base);
        Map<String, SemanticRelation> targetRelations = relationMap(target);
        for (Map.Entry<String, SemanticRelation> entry : targetRelations.entrySet()) {
            if (!baseRelations.containsKey(entry.getKey())) {
                relationChanges.add(relationChange("ADDED", null, entry.getValue()));
            } else if (!sameRelation(baseRelations.get(entry.getKey()), entry.getValue())) {
                relationChanges.add(relationChange("UPDATED",
                        baseRelations.get(entry.getKey()), entry.getValue()));
            }
        }
        for (Map.Entry<String, SemanticRelation> entry : baseRelations.entrySet()) {
            if (!targetRelations.containsKey(entry.getKey())) {
                relationChanges.add(relationChange("REMOVED", entry.getValue(), null));
            }
        }
        result.put("datasets", datasetChanges);
        result.put("relations", relationChanges);
        result.put("datasetAdded", count(datasetChanges, "ADDED"));
        result.put("datasetRemoved", count(datasetChanges, "REMOVED"));
        result.put("datasetUpdated", count(datasetChanges, "UPDATED"));
        result.put("relationAdded", count(relationChanges, "ADDED"));
        result.put("relationRemoved", count(relationChanges, "REMOVED"));
        result.put("relationUpdated", count(relationChanges, "UPDATED"));
        return result;
    }

    private Map<String, Object> change(String action, String code, String name,
                                       Object before, Object after) {
        Map<String, Object> item = new LinkedHashMap<>();
        item.put("action", action);
        item.put("code", code);
        item.put("name", name);
        item.put("before", before);
        item.put("after", after);
        return item;
    }

    private Map<String, Object> relationChange(String action, SemanticRelation before, SemanticRelation after) {
        Map<String, Object> item = new LinkedHashMap<>();
        item.put("action", action);
        item.put("before", before);
        item.put("after", after);
        return item;
    }

    private Map<String, Object> compareDataset(SemanticDataset before, SemanticDataset after) {
        Map<String, Object> fields = new LinkedHashMap<>();
        putDiff(fields, "name", before.getName(), after.getName());
        putDiff(fields, "domain", before.getDomain(), after.getDomain());
        putDiff(fields, "schema", before.getSchema(), after.getSchema());
        putDiff(fields, "table", before.getTable(), after.getTable());
        putDiff(fields, "description", before.getDescription(), after.getDescription());
        putDiff(fields, "keywords", before.getKeywords(), after.getKeywords());
        putDiff(fields, "defaultColumns", before.getDefaultColumns(), after.getDefaultColumns());
        Map<String, SemanticColumn> oldColumns = columns(before);
        Map<String, SemanticColumn> newColumns = columns(after);
        List<String> added = new ArrayList<>();
        List<String> removed = new ArrayList<>();
        List<String> changed = new ArrayList<>();
        for (String name : newColumns.keySet()) {
            if (!oldColumns.containsKey(name)) {
                added.add(name);
            } else if (!sameColumn(oldColumns.get(name), newColumns.get(name))) {
                changed.add(name);
            }
        }
        for (String name : oldColumns.keySet()) {
            if (!newColumns.containsKey(name)) {
                removed.add(name);
            }
        }
        if (!added.isEmpty()) {
            fields.put("columnsAdded", added);
        }
        if (!removed.isEmpty()) {
            fields.put("columnsRemoved", removed);
        }
        if (!changed.isEmpty()) {
            fields.put("columnsUpdated", changed);
        }
        return fields;
    }

    private Map<String, SemanticRelation> relationMap(SemanticModel model) {
        Map<String, SemanticRelation> map = new LinkedHashMap<>();
        for (SemanticRelation relation : model.getRelations()) {
            map.put(key(relation), relation);
        }
        return map;
    }

    private String key(SemanticRelation relation) {
        return relation.getLeftDataset() + "." + relation.getLeftColumn()
                + "->" + relation.getRightDataset() + "." + relation.getRightColumn();
    }

    private boolean sameRelation(SemanticRelation a, SemanticRelation b) {
        return eq(a.getJoinType(), b.getJoinType()) && eq(a.getCardinality(), b.getCardinality());
    }

    private boolean sameColumn(SemanticColumn a, SemanticColumn b) {
        return eq(a.getName(), b.getName()) && eq(a.getBusinessName(), b.getBusinessName())
                && eq(a.getType(), b.getType()) && eq(a.getRole(), b.getRole())
                && eq(a.getDescription(), b.getDescription())
                && eq(String.valueOf(a.getAliases()), String.valueOf(b.getAliases()));
    }

    private Map<String, SemanticColumn> columns(SemanticDataset dataset) {
        Map<String, SemanticColumn> map = new LinkedHashMap<>();
        for (SemanticColumn column : dataset.getColumns()) {
            map.put(column.getName(), column);
        }
        return map;
    }

    private void putDiff(Map<String, Object> fields, String key, Object before, Object after) {
        if (!eq(String.valueOf(before), String.valueOf(after))) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("before", before);
            item.put("after", after);
            fields.put(key, item);
        }
    }

    private int count(List<Map<String, Object>> items, String action) {
        int count = 0;
        for (Map<String, Object> item : items) {
            if (action.equals(item.get("action"))) {
                count++;
            }
        }
        return count;
    }

    private boolean eq(String a, String b) {
        return a == null ? b == null : a.equals(b);
    }
}
