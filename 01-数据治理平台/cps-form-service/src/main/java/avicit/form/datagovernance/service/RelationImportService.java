package avicit.form.datagovernance.service;

import avicit.form.datagovernance.dao.RelationConfigDao;
import avicit.form.datagovernance.dao.OracleMetaDao;
import avicit.form.datagovernance.entity.RelationConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import com.baomidou.dynamic.datasource.annotation.DS;

@Service
@DS("lcqd")
public class RelationImportService {
    private static final Logger log = LoggerFactory.getLogger(RelationImportService.class);
    @Autowired private RelationConfigDao relationConfigDao;
    @Autowired private OracleMetaDao oracleMetaDao;

    /**
     * 业务方法：parseAndValidate。
     *
     * @param csvText String
     * @param defaultTablespace String
     *
     * @return Map<String, Object> 结果键值对
     */
    public Map<String, Object> parseAndValidate(String csvText, String defaultTablespace) {
        Map<String, Object> result = new HashMap<>();
        List<Map<String, Object>> details = new ArrayList<>();
        int total = 0, valid = 0, failed = 0;
        String[] lines = csvText.split("\\r?\\n");
        if (lines.length == 0) {
            result.put("total", 0); result.put("valid", 0); result.put("failed", 0);
            result.put("details", details);
            return result;
        }
        int startIdx = 0;
        if (lines[0] != null && (lines[0].contains("子表") || lines[0].toLowerCase().contains("child"))) {
            startIdx = 1;
        }
        // 预加载全量数据用于唯一性检查（仅一次查询）
        List<RelationConfig> allExisting = null;
        try {
            allExisting = relationConfigDao.selectAll();
        } catch (Exception e) {
            log.warn("预加载全量关系数据失败: {}", e.getMessage());
        }
        for (int i = startIdx; i < lines.length; i++) {
            String line = lines[i].trim();
            if (line.isEmpty()) continue;
            total++;
            String[] cols = line.split(",", -1);
            if (cols.length < 4) {
                Map<String, Object> detail = new HashMap<>();
                detail.put("row", i + 1); detail.put("childTable", cols.length > 0 ? cols[0].trim() : "");
                detail.put("childColumn", cols.length > 1 ? cols[1].trim() : "");
                detail.put("parentTable", cols.length > 2 ? cols[2].trim() : "");
                detail.put("parentColumn", cols.length > 3 ? cols[3].trim() : "");
                detail.put("status", "FAILED"); detail.put("message", "列数不足，至少需要4列(子表,子表字段,主表,主表字段)");
                details.add(detail); failed++; continue;
            }
            Map<String, Object> detail = validateRow(cols, i + 1, defaultTablespace, allExisting);
            details.add(detail);
            if ("VALID".equals(detail.get("status"))) valid++;
            else failed++;
        }
        result.put("total", total); result.put("valid", valid); result.put("failed", failed);
        result.put("details", details);
        return result;
    }

    private Map<String, Object> validateRow(String[] cols, int rowNum, String defaultTablespace,
                                             List<RelationConfig> allExisting) {
        Map<String, Object> detail = new HashMap<>();
        String childTable = cols[0].trim();
        String childColumn = cols[1].trim();
        String parentTable = cols[2].trim();
        String parentColumn = cols[3].trim();
        String childTspace = cols.length > 4 ? cols[4].trim() : (defaultTablespace != null ? defaultTablespace : "");
        String parentTspace = cols.length > 5 ? cols[5].trim() : (defaultTablespace != null ? defaultTablespace : "");
        String relationType = cols.length > 6 ? cols[6].trim() : "FK";
        String keyName = cols.length > 7 ? cols[7].trim() : "";
        String confidenceStr = cols.length > 8 ? cols[8].trim() : "";
        String description = cols.length > 9 ? cols[9].trim() : "";

        detail.put("row", rowNum);
        detail.put("childTable", childTable);
        detail.put("childColumn", childColumn);
        detail.put("parentTable", parentTable);
        detail.put("parentColumn", parentColumn);
        detail.put("childTablespace", childTspace);
        detail.put("parentTablespace", parentTspace);
        detail.put("relationType", relationType);
        detail.put("keyName", keyName);
        detail.put("description", description);

        // 1. 必填字段检查
        if (childTable.isEmpty() || childColumn.isEmpty() || parentTable.isEmpty() || parentColumn.isEmpty()) {
            detail.put("status", "FAILED");
            detail.put("message", "必填字段为空（子表/子表字段/主表/主表字段）");
            return detail;
        }
        // 2. 自引用检查
        if (childTable.equalsIgnoreCase(parentTable)) {
            detail.put("status", "FAILED");
            detail.put("message", "子表和主表不能相同");
            return detail;
        }
        // 3. 唯一性检查（使用全量数据过滤，Entity 字段访问）
        try {
            if (allExisting != null) {
                for (RelationConfig ex : allExisting) {
                    if (childTable.equals(ex.getChildTable()) && childColumn.equals(ex.getChildColumn())
                        && parentTable.equals(ex.getParentTable()) && parentColumn.equals(ex.getParentColumn())) {
                        String st = ex.getStatus();
                        if (!"DELETED".equals(st)) {
                            detail.put("status", "FAILED");
                            detail.put("message", "关系已存在（四元组重复）");
                            return detail;
                        }
                    }
                }
            }
        } catch (Exception e) {
            log.warn("唯一性检查失败: {}", e.getMessage());
        }
        detail.put("status", "VALID");
        detail.put("message", "校验通过");
        detail.put("confidence", confidenceStr.isEmpty() ? 0.8 : Double.parseDouble(confidenceStr));
        return detail;
    }

    /**
     * 业务方法：batchInsert。
     *
     * @param rows Object>>
     *
     * @return int 影响行数或计数
     */
    @Transactional(rollbackFor = Exception.class)
    public int batchInsert(List<Map<String, Object>> rows) {
        List<RelationConfig> toInsert = new ArrayList<>();
        for (Map<String, Object> row : rows) {
            RelationConfig entity = new RelationConfig();
            entity.setChildTable((String) row.get("childTable"));
            entity.setChildColumn((String) row.get("childColumn"));
            entity.setParentTable((String) row.get("parentTable"));
            entity.setParentColumn((String) row.get("parentColumn"));
            entity.setChildTablespace((String) row.getOrDefault("childTablespace", ""));
            entity.setParentTablespace((String) row.getOrDefault("parentTablespace", ""));
            entity.setKeyName((String) row.getOrDefault("keyName", ""));
            entity.setRelationType((String) row.getOrDefault("relationType", "FK"));
            entity.setDescription((String) row.getOrDefault("description", ""));
            entity.setConfidence(row.get("confidence") instanceof Double ? (Double) row.get("confidence") :
                    row.get("confidence") instanceof Number ? ((Number) row.get("confidence")).doubleValue() : 0.8);
            entity.setSource("MANUAL");
            entity.setStatus("APPROVED");
            toInsert.add(entity);
        }
        int batchSize = 100;
        int totalInserted = 0;
        for (int i = 0; i < toInsert.size(); i += batchSize) {
            int end = Math.min(i + batchSize, toInsert.size());
            List<RelationConfig> batch = toInsert.subList(i, end);
            try {
                relationConfigDao.batchInsert(batch);
                totalInserted += batch.size();
            } catch (Exception e) {
                log.warn("批量插入失败(第{}批): {}", i/batchSize, e.getMessage());
                // 逐条回退插入
                for (RelationConfig record : batch) {
                    try {
                        List<RelationConfig> single = new ArrayList<>();
                        single.add(record);
                        relationConfigDao.batchInsert(single);
                        totalInserted++;
                    } catch (Exception e2) {
                        log.warn("单条插入失败: {} -> {}", record.getChildTable(), e2.getMessage());
                    }
                }
            }
        }
        return totalInserted;
    }

    /**
     * 业务方法：parseMultipartFile。
     *
     * @param file MultipartFile
     *
     * @return String 结果字符串
     */
    public String parseMultipartFile(MultipartFile file) throws IOException {
        StringBuilder sb = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(file.getInputStream(), "UTF-8"))) {
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line).append("\n");
            }
        }
        return sb.toString();
    }
}
