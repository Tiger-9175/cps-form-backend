package avicit.form.datagovernance.service;

import avicit.form.datagovernance.dao.RelationOperationLogDao;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import com.baomidou.dynamic.datasource.annotation.DS;

@Service
@DS("lcqd")
public class RelationOperationLogService {

    private static final Logger log = LoggerFactory.getLogger(RelationOperationLogService.class);

    @Autowired
    private RelationOperationLogDao relationOperationLogDao;

    @Autowired
    private ObjectMapper objectMapper;

    @Value("${datagov.system-operator:SYSTEM}")
    private String systemOperator;

    public List<Map<String, Object>> getLogsByRelationId(String relationId) {
        return relationOperationLogDao.selectByRelationId(relationId);
    }

    /**
     * 获取LogsByPage。
     *
     * @return Map<String, Object> 结果键值对
     */
    public Map<String, Object> getLogsByPage(String operationType, String childTable,
                                              int pageNum, int pageSize) {
        int total = relationOperationLogDao.selectCount(operationType, childTable);
        int startRow = (pageNum - 1) * pageSize;
        int endRow = startRow + pageSize;

        List<Map<String, Object>> list = relationOperationLogDao.selectByPage(
                operationType, childTable, startRow, endRow);

        Map<String, Object> result = new HashMap<>();
        result.put("list", list);
        result.put("total", total);
        return result;
    }

    // ========== Controller 兼容方法 ==========

    /**
     * 通用操作日志记录（灵活参数）
     *
     * <p><b>参数语义</b>（P4 修复：原 operator 参数被误用为描述文案，现已拆分为 operator + description）：</p>
     * <ul>
     *   <li>{@code operationType}：操作类型，如 "ADD"/"UPDATE"/"DELETE"/"BATCH_APPROVE"</li>
     *   <li>{@code childTable}：受影响的子表名（无法获取时传 null）</li>
     *   <li>{@code params}：操作入参快照（JSON 序列化后存入 PARAMS 字段）</li>
     *   <li>{@code detail}：详细信息，如旧值快照（JSON 序列化后存入 DETAIL 字段）</li>
     *   <li>{@code operator}：操作人（为 null 时自动取 ${datagov.system-operator}）</li>
     *   <li>{@code description}：操作描述文案，如 "手动新增关系配置"</li>
     * </ul>
     */
    public void logOperation(String operationType, String childTable, Map<String, Object> params,
                              Map<String, Object> detail, String operator, String description) {
        try {
            Map<String, Object> record = new HashMap<>();
            record.put("operationType", operationType);
            record.put("childTable", childTable);
            record.put("operator", operator != null ? operator : systemOperator);
            record.put("description", description);
            if (params != null) {
                record.put("params", objectMapper.writeValueAsString(params));
            }
            if (detail != null) {
                record.put("detail", objectMapper.writeValueAsString(detail));
            }
            relationOperationLogDao.insert(record);
        } catch (JsonProcessingException e) {
            log.error("操作日志序列化失败: {}", e.getMessage());
        }
    }

    /**
     * 批量操作日志
     *
     * <p><b>参数语义</b>（P4 修复：原 operator 参数被误用为描述文案，现已拆分为 operator + description）：</p>
     * <ul>
     *   <li>{@code operationType}：操作类型，如 "BATCH_DELETE"/"BATCH_APPROVE"</li>
     *   <li>{@code ids}：受影响的关系 ID 列表（每条 ID 生成一条日志）</li>
     *   <li>{@code operator}：操作人（为 null 时自动取 ${datagov.system-operator}）</li>
     *   <li>{@code description}：操作描述文案，如 "批量删除关系配置"</li>
     * </ul>
     */
    public void logBatchOperation(String operationType, List<Long> ids, String operator, String description) {
        try {
            Map<String, Object> params = new HashMap<>();
            params.put("ids", ids);
            String paramsJson = objectMapper.writeValueAsString(params);
            for (Long id : ids) {
                Map<String, Object> record = new HashMap<>();
                record.put("operationType", operationType);
                record.put("relationId", id);
                record.put("operator", operator != null ? operator : systemOperator);
                record.put("description", description);
                record.put("params", paramsJson);
                relationOperationLogDao.insert(record);
            }
        } catch (JsonProcessingException e) {
            log.error("批量操作日志序列化失败: {}", e.getMessage());
        }
    }
}
