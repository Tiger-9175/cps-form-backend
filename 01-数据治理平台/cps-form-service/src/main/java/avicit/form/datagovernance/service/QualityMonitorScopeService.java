package avicit.form.datagovernance.service;

import avicit.form.datagovernance.common.DataGovernanceException;
import avicit.form.datagovernance.common.EntityConvertUtil;
import avicit.form.datagovernance.dao.QualityMonitorScopeDao;
import avicit.form.datagovernance.entity.QualityMonitorScope;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import com.baomidou.dynamic.datasource.annotation.DS;

/**
 * 质量监控范围-受控库清单服务
 *
 * <p>负责维护纳入质量监控的库（schema）清单，是各 Mapper 中 owner 过滤条件的
 * 唯一取值来源。核心能力：</p>
 * <ul>
 *   <li>清单查询：按状态查看已纳管、待确认、已排除的库</li>
 *   <li>候选发现：扫描 ALL_USERS 找出未登记的业务 schema（不自动启用）</li>
 *   <li>状态流转：待确认 → 已纳管 / 已排除（需人工确认，避免误纳系统 schema）</li>
 *   <li>对象数刷新：同步最新的对象数量，便于评估纳管范围</li>
 * </ul>
 *
 * @author datagovernance Team
 * @since 2026-09-11
 */
@Service
@DS("lcqd")
public class QualityMonitorScopeService {

    private static final Logger log = LoggerFactory.getLogger(QualityMonitorScopeService.class);

    /** 范围类型：同实例 schema */
    private static final String SCOPE_TYPE_SCHEMA = "SCHEMA";
    /** 状态：待确认 */
    private static final String STATUS_DISCOVERED = "DISCOVERED";
    /** 状态：已纳管 */
    private static final String STATUS_ENABLED = "ENABLED";
    /** 状态：已排除 */
    private static final String STATUS_DISABLED = "DISABLED";

    @Autowired
    private QualityMonitorScopeDao qualityMonitorScopeDao;

    /**
     * 查询受控清单。
     *
     * @param status 状态筛选（DISCOVERED/ENABLED/DISABLED），为空表示全部
     * @return 清单列表
     */
    public List<Map<String, Object>> listScopes(String status) {
        List<QualityMonitorScope> scopes = qualityMonitorScopeDao.findScopes(status);
        return EntityConvertUtil.toMapList(scopes);
    }

    /**
     * 自动发现候选库并登记为"待确认"。
     *
     * <p>仅入库登记，不会自动启用——是否纳入监控由管理员在界面确认，
     * 避免把系统 schema 或临时库误纳入检查范围。</p>
     *
     * @return 发现结果：discoveredCount（本次新增数）、candidates（本次新增的候选列表）
     */
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> discoverCandidates() {
        List<Map<String, Object>> candidates = qualityMonitorScopeDao.findCandidates();
        List<Map<String, Object>> inserted = new ArrayList<>();
        for (Map<String, Object> candidate : candidates) {
            String scopeName = toStr(candidate.get("scopeName"));
            if (scopeName == null || scopeName.isEmpty()) {
                continue;
            }
            QualityMonitorScope scope = new QualityMonitorScope();
            scope.setScopeType(SCOPE_TYPE_SCHEMA);
            scope.setScopeName(scopeName);
            scope.setTableCnt(toInt(candidate.get("tableCnt")));
            scope.setStatus(STATUS_DISCOVERED);
            scope.setEnabled(0);
            scope.setRemark("系统自动发现，待人工确认");
            qualityMonitorScopeDao.insertScope(scope);
            inserted.add(createCandidateView(scope));
        }
        log.info("监控范围候选发现完成，本轮新增待确认 {} 条", inserted.size());
        Map<String, Object> result = new HashMap<>(4);
        result.put("discoveredCount", inserted.size());
        result.put("candidates", inserted);
        return result;
    }

    /**
     * 确认纳入监控范围。
     *
     * @param id       清单项主键
     * @param operator 操作人
     * @param remark   备注，可为空
     */
    @Transactional(rollbackFor = Exception.class)
    public void confirmScope(Long id, String operator, String remark) {
        updateScopeStatus(id, STATUS_ENABLED, 1, operator, remark);
        log.info("监控范围确认纳管，id={}，操作人={}", id, operator);
    }

    /**
     * 排除监控范围。
     *
     * @param id       清单项主键
     * @param operator 操作人
     * @param remark   备注，可为空
     */
    @Transactional(rollbackFor = Exception.class)
    public void disableScope(Long id, String operator, String remark) {
        updateScopeStatus(id, STATUS_DISABLED, 0, operator, remark);
        log.info("监控范围已排除，id={}，操作人={}", id, operator);
    }

    /**
     * 刷新清单项的对象数。
     *
     * @param id 清单项主键
     * @return 刷新后的对象数
     */
    @Transactional(rollbackFor = Exception.class)
    public int refreshTableCount(Long id) {
        QualityMonitorScope scope = requireScope(id);
        int tableCnt = qualityMonitorScopeDao.countTablesByOwner(scope.getScopeName());
        qualityMonitorScopeDao.updateTableCnt(id, tableCnt);
        log.info("监控范围对象数已刷新，scopeName={}，tableCnt={}", scope.getScopeName(), tableCnt);
        return tableCnt;
    }

    /**
     * 查询当前已启用的 owner 清单。
     *
     * @return 已启用的 owner 名称列表
     */
    public List<String> getEnabledScopeNames() {
        return qualityMonitorScopeDao.findEnabledScopeNames();
    }

    /**
     * 变更清单项状态。
     *
     * @param id       清单项主键
     * @param status   目标状态
     * @param enabled  是否启用
     * @param operator 操作人
     * @param remark   备注
     */
    private void updateScopeStatus(Long id, String status, Integer enabled, String operator, String remark) {
        requireScope(id);
        qualityMonitorScopeDao.updateStatus(id, status, enabled, operator, remark);
    }

    /**
     * 校验清单项存在性。
     *
     * @param id 清单项主键
     * @return 清单项
     * @throws DataGovernanceException 清单项不存在时抛出
     */
    private QualityMonitorScope requireScope(Long id) {
        if (id == null) {
            throw new DataGovernanceException("清单项 ID 不能为空");
        }
        QualityMonitorScope scope = qualityMonitorScopeDao.findById(id);
        if (scope == null) {
            throw new DataGovernanceException("监控范围清单项不存在，id=" + id);
        }
        return scope;
    }

    /**
     * 构造候选视图对象，用于返回给前端展示。
     *
     * @param scope 清单项
     * @return 视图 Map
     */
    private Map<String, Object> createCandidateView(QualityMonitorScope scope) {
        Map<String, Object> view = new HashMap<>(4);
        view.put("id", scope.getId());
        view.put("scopeName", scope.getScopeName());
        view.put("tableCnt", scope.getTableCnt());
        return view;
    }

    /**
     * 安全转换为字符串。
     *
     * @param value 原始值
     * @return 字符串，原始值为 null 时返回 null
     */
    private String toStr(Object value) {
        return value == null ? null : String.valueOf(value);
    }

    /**
     * 安全转换为整数。
     *
     * @param value 原始值
     * @return 整数，无法转换时返回 0
     */
    private int toInt(Object value) {
        if (value instanceof Number) {
            return ((Number) value).intValue();
        }
        if (value == null) {
            return 0;
        }
        try {
            return Integer.parseInt(String.valueOf(value));
        } catch (NumberFormatException e) {
            log.warn("对象数转换失败，原始值={}", value);
            return 0;
        }
    }
}
