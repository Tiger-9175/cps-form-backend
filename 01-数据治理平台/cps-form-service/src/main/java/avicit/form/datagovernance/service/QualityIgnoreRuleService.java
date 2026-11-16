package avicit.form.datagovernance.service;

import avicit.form.datagovernance.common.DataGovernanceException;
import avicit.form.datagovernance.common.EntityConvertUtil;
import avicit.form.datagovernance.dto.QualityIgnoreRuleCreateRequest;
import avicit.form.datagovernance.dao.QualityIgnoreDao;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import com.baomidou.dynamic.datasource.annotation.DS;

@Service
@DS("lcqd")
public class QualityIgnoreRuleService {

    private static final Logger log = LoggerFactory.getLogger(QualityIgnoreRuleService.class);

    @Autowired
    private QualityIgnoreDao qualityIgnoreDao;

    public List<Map<String, Object>> findAllIgnoreRules() {
        return EntityConvertUtil.toMapList(qualityIgnoreDao.findAllIgnoreRules());
    }

    /**
     * 启用/停用忽略规则（P1-8）。
     *
     * <p>停用后规则仍保留在库中，但不参与检查抑制——便于"临时关闭观察影响"，
     * 而不是删除后无法追溯。</p>
     *
     * @param id       规则 ID
     * @param enabled  1 启用 / 0 停用
     * @param operator 操作人
     * @return 影响行数
     * @throws DataGovernanceException ID 为空或规则不存在时抛出
     */
    @Transactional(rollbackFor = Exception.class)
    public int updateEnabled(Long id, Integer enabled, String operator) {
        if (id == null) {
            throw new DataGovernanceException("忽略规则 ID 不能为空");
        }
        if (enabled == null || (enabled != 1 && enabled != 0)) {
            throw new DataGovernanceException("enabled 取值必须为 1(启用) 或 0(停用)");
        }
        int n = qualityIgnoreDao.updateEnabled(id, enabled, operator);
        if (n == 0) {
            throw new DataGovernanceException("忽略规则不存在：id=" + id);
        }
        log.info("忽略规则状态更新：id={}, enabled={}, operator={}", id, enabled, operator);
        return n;
    }

    /**
     * 按主键删除忽略规则（P1-8）。
     *
     * @param id 规则 ID
     * @return 影响行数
     * @throws DataGovernanceException 规则不存在时抛出
     */
    @Transactional(rollbackFor = Exception.class)
    public int deleteById(Long id) {
        if (id == null) {
            throw new DataGovernanceException("忽略规则 ID 不能为空");
        }
        int n = qualityIgnoreDao.deleteById(id);
        if (n == 0) {
            throw new DataGovernanceException("忽略规则不存在：id=" + id);
        }
        log.info("忽略规则已删除：id={}", id);
        return n;
    }

    public Map<String, Object> findByCompositeKey(String tableName, String columnName, String issueType) {
        return EntityConvertUtil.toMap(qualityIgnoreDao.findByCompositeKey(tableName, columnName, issueType));
    }

    public void insertIgnoreRule(Map<String, Object> params) {
        qualityIgnoreDao.insertIgnoreRule(params);
    }

    /**
     * 新增忽略规则（DTO 重载）。
     * <p>将 DTO 转为 Map 后委托给原 Map 方法，保持原业务逻辑不变。</p>
     * <p>createBy 为空时默认填充 DBA_ADMIN（保持与原 Controller 行为一致）。
     * DAO insert 通过 selectKey 将生成的 ID 回写到 Map，因此返回 Map 以便调用方读取 ID。</p>
     *
     * @param request 质量问题忽略规则新增请求 DTO
     * @return 包含回写 ID 的 Map
     */
    public Map<String, Object> insertIgnoreRule(QualityIgnoreRuleCreateRequest request) {
        // 将 DTO 转为 Map，保持与原 Map 方法一致的键
        Map<String, Object> params = new HashMap<>();
        if (request != null) {
            params.put("tableName", request.getTableName());
            params.put("issueType", request.getIssueType());
            if (request.getColumnName() != null) {
                params.put("columnName", request.getColumnName());
            }
            if (request.getReason() != null) {
                params.put("reason", request.getReason());
            }
            if (request.getCreateBy() != null) {
                params.put("createBy", request.getCreateBy());
            }
        }
        // 保持与原 Controller 行为一致：createBy 默认 DBA_ADMIN
        if (params.get("createBy") == null) {
            params.put("createBy", "DBA_ADMIN");
        }
        // 委托原 Map 方法，DAO 会将生成的 ID 回写到 params
        insertIgnoreRule(params);
        return params;
    }

    public int deleteByCompositeKey(String tableName, String columnName, String issueType) {
        return qualityIgnoreDao.deleteByCompositeKey(tableName, columnName, issueType);
    }
}