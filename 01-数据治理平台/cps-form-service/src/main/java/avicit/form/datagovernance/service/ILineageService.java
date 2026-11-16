package avicit.form.datagovernance.service;

import avicit.form.datagovernance.dto.LineageAddRequest;

import java.util.List;
import java.util.Map;

public interface ILineageService {

    List<Map<String, Object>> getApprovedRelations();

    List<Map<String, Object>> getApprovedRelationsEnhanced();

    List<Map<String, Object>> getLineageDownstream(String tableName, int maxDepth);

    List<Map<String, Object>> getLineageUpstream(String tableName, int maxDepth);

    List<Map<String, Object>> getLineage(String tableName, String direction, int maxDepth);

    List<Map<String, Object>> getLineagePaths(String tableName, String direction, int maxDepth);

    List<Map<String, Object>> getPaths(String tableName, String direction, int maxDepth);

    Map<String, Object> getLineageStats(String tableName, String direction, int maxDepth);

    List<Map<String, Object>> getLineageGraph(String tableName, String columnName, String direction);

    Map<String, Object> getLineageGraphAsMap(String tableName, String tablespace, String direction);

    List<Map<String, Object>> getLineageList(String tableName, String columnName);

    void addLineage(Map<String, Object> body);

    void addLineage(LineageAddRequest request);

    void deleteLineage(Long id);
}
