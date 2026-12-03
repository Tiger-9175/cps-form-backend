package avicit.form.datagovernance.service;

import com.baomidou.dynamic.datasource.annotation.DS;
import avicit.form.datagovernance.common.base.BaseServiceImpl;
import avicit.form.datagovernance.dao.EtlPipelineMapper;
import avicit.form.datagovernance.entity.EtlExecutionLog;
import avicit.form.datagovernance.entity.EtlPipeline;
import avicit.form.datagovernance.service.WarehouseQualityRuleService.QualityCheckResult;
import avicit.form.datagovernance.service.WarehouseQualityRuleService.QualityCheckResult.CheckDetail;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service

@DS("lcqd")
public class EtlPipelineServiceImpl extends BaseServiceImpl<EtlPipelineMapper, EtlPipeline> implements IEtlPipelineService {

    private static final DateTimeFormatter DT_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    @Autowired
    private IEtlExecutionLogService etlExecutionLogService;

    @Autowired
    private WarehouseQualityRuleService warehouseQualityRuleService;

    @Override
    public Map<String, Object> start(Long id) {
        return changeStatus(id, "RUNNING", "启动成功");
    }

    @Override
    public Map<String, Object> stop(Long id) {
        return changeStatus(id, "PAUSED", "暂停成功");
    }

    private Map<String, Object> changeStatus(Long id, String status, String message) {
        Map<String, Object> r = new HashMap<>();
        EtlPipeline p = baseMapper.selectById(id);
        if (p == null) {
            r.put("success", false);
            r.put("message", "管道不存在");
            return r;
        }
        p.setStatus(status);
        baseMapper.updateById(p);
        r.put("success", true);
        r.put("message", message);
        r.put("status", status);
        return r;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> execute(Long id) {
        Map<String, Object> r = new HashMap<>();
        EtlPipeline p = baseMapper.selectById(id);
        if (p == null) {
            r.put("success", false);
            r.put("message", "管道不存在");
            return r;
        }

        String now = LocalDateTime.now().format(DT_FMT);
        p.setLastRunTime(now);
        // 决策1（2026-08-31 评审确认）：STATUS 枚举不变，保持 SUCCESS；门禁结果用 GATE_STATUS 独立表达
        p.setLastRunStatus("SUCCESS");
        baseMapper.updateById(p);

        // P2a：执行后自动质量门禁（目标表存在则按表检查）
        String gateStatus = "NONE";
        String gateSummary = "";
        List<Map<String, Object>> gateChecks = new ArrayList<>();
        String targetTable = p.getTargetTable();
        StringBuilder detailLog = new StringBuilder("[INFO] 手动执行完成");
        if (targetTable == null || targetTable.trim().isEmpty()) {
            gateStatus = "NONE";
            gateSummary = "未配置目标物理表，跳过质量门禁检查";
            detailLog.append("\n[GATE] 门禁状态: NONE（未配置目标物理表，跳过质量门禁检查）");
        } else {
            QualityCheckResult gate = warehouseQualityRuleService.executeCheck(targetTable.trim());
            gateStatus = gate.getOverallStatus();
            gateSummary = gate.getSummary() == null ? "" : gate.getSummary();
            detailLog.append("\n[GATE] 门禁状态: ").append(gateStatus)
                     .append("（目标表 ").append(targetTable.trim()).append("）")
                     .append("\n[GATE] 汇总: ").append(gateSummary);
            if (gate.getChecks() != null) {
                for (CheckDetail d : gate.getChecks()) {
                    detailLog.append("\n[GATE] - ").append(d.getRuleName())
                             .append(" [").append(d.getRuleSeverity()).append("] ")
                             .append(d.getStatus()).append("：").append(d.getMessage());
                    Map<String, Object> check = new HashMap<>();
                    check.put("ruleName", d.getRuleName());
                    check.put("ruleDimension", d.getRuleDimension());
                    check.put("severity", d.getRuleSeverity());
                    check.put("operator", d.getOperator());
                    check.put("threshold", d.getThreshold());
                    check.put("actualValue", d.getActualValue());
                    check.put("status", d.getStatus());
                    check.put("message", d.getMessage());
                    gateChecks.add(check);
                }
            }
        }

        EtlExecutionLog log = new EtlExecutionLog();
        log.setPipelineId(id);
        log.setExecutionId("EXEC" + now.replaceAll("[-: ]", "") + "_" + id);
        log.setTriggerType("MANUAL");
        log.setStartTime(now);
        log.setEndTime(now);
        log.setDurationMs(0L);
        log.setStatus("SUCCESS");
        log.setRecordsRead(0L);
        log.setRecordsWritten(0L);
        log.setRecordsFailed(0L);
        log.setGateStatus(gateStatus);
        log.setGateSummary(gateSummary);
        log.setDetailLog(detailLog.toString());
        log.setCreateTime(now);
        etlExecutionLogService.save(log);

        r.put("success", true);
        r.put("message", gateStatus.equals("BLOCK") ? "执行完成但被质量门禁拦截（BLOCK）" : "执行成功");
        r.put("lastRunTime", now);
        r.put("executionId", log.getExecutionId());
        r.put("gateStatus", gateStatus);
        r.put("gateSummary", gateSummary);
        r.put("gateChecks", gateChecks);
        return r;
    }

    @Override
    public List<EtlExecutionLog> getLogs(Long pipelineId) {
        return etlExecutionLogService.listByPipelineId(pipelineId);
    }
}
