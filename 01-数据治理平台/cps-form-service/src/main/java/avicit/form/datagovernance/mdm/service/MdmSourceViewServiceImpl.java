package avicit.form.datagovernance.mdm.service;

import java.util.HashMap;
import com.fasterxml.jackson.databind.ObjectMapper;
import avicit.form.datagovernance.mdm.entity.MdmRecord;
import avicit.form.datagovernance.mdm.dao.MdmSourceViewDao;
import avicit.form.datagovernance.mdm.entity.MdmSourceView;
import avicit.form.datagovernance.mdm.entity.MdmFieldMapping;
import avicit.form.datagovernance.mdm.entity.MdmSyncLog;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import com.baomidou.dynamic.datasource.annotation.DS;

/**
 * MDM 源视图 Service 实现。
 * <p>
 * 提供源视图配置的 CRUD、字段映射管理（先删后插）、同步日志记录
 * 以及基于 SQL 的数据预览与全量抽取。
 * </p>
 *
 * @author OracleTrac Team
 * @since V4.0.0
 */
@Service
@DS("lcqd")
public class MdmSourceViewServiceImpl implements MdmSourceViewService {

    private static final Logger log = LoggerFactory.getLogger(MdmSourceViewServiceImpl.class);

    @Autowired
    private MdmSourceViewDao mdmSourceViewDao;

    /** 采集写入主数据记录（2026-11-24 新增） */
    @Autowired
    private avicit.form.datagovernance.mdm.dao.MdmRecordDao mdmRecordDao;

    /** 无编码时调域编码规则生成 */
    @Autowired
    private MdmDomainService mdmDomainService;

    private static final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    public MdmSourceView getSourceView(Long id) {
        log.debug("获取源视图, id={}", id);
        return mdmSourceViewDao.findSourceViewById(id);
    }

    @Override
    public List<MdmSourceView> listSourceViewsByDomain(Long domainId) {
        log.debug("查询域下源视图, domainId={}", domainId);
        List<MdmSourceView> list = mdmSourceViewDao.findSourceViewByDomainId(domainId);
        return list != null ? list : Collections.emptyList();
    }

    @Override
    public List<MdmSourceView> listAllSourceViews() {
        log.debug("查询全部源视图");
        List<MdmSourceView> list = mdmSourceViewDao.findAllSourceViews();
        return list != null ? list : Collections.emptyList();
    }

    @Override
    public MdmSourceView createSourceView(MdmSourceView view) {
        log.info("创建源视图, viewName={}, domainId={}", view.getViewName(), view.getDomainId());
        mdmSourceViewDao.insertSourceView(view);
        return view;
    }

    @Override
    public MdmSourceView updateSourceView(MdmSourceView view) {
        log.info("更新源视图, id={}", view.getId());
        mdmSourceViewDao.updateSourceView(view);
        return view;
    }

    @Override
    public void deleteSourceView(Long id) {
        log.info("删除源视图, id={}", id);
        mdmSourceViewDao.deleteSourceView(id);
    }

    @Override
    public void updateSyncStatus(MdmSourceView view) {
        log.info("更新同步状态, id={}, syncStatus={}", view.getId(), view.getLastSyncStatus());
        mdmSourceViewDao.updateSyncStatus(view);
    }

    @Override
    public List<MdmFieldMapping> getMappingsByViewId(Long sourceViewId) {
        log.debug("查询字段映射, sourceViewId={}", sourceViewId);
        List<MdmFieldMapping> list = mdmSourceViewDao.findMappingsByViewId(sourceViewId);
        return list != null ? list : Collections.emptyList();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void saveMappings(Long sourceViewId, List<MdmFieldMapping> mappings) {
        log.info("保存字段映射, sourceViewId={}, count={}", sourceViewId,
                 mappings != null ? mappings.size() : 0);
        mdmSourceViewDao.deleteMappingsByViewId(sourceViewId);
        if (mappings != null && !mappings.isEmpty()) {
            for (MdmFieldMapping mapping : mappings) {
                mapping.setSourceViewId(sourceViewId);
                mdmSourceViewDao.insertMapping(mapping);
            }
        }
    }

    @Override
    public void insertSyncLog(MdmSyncLog syncLog) {
        log.info("插入同步日志, sourceViewId={}, status={}", syncLog.getSourceViewId(), syncLog.getStatus());
        mdmSourceViewDao.insertSyncLog(syncLog);
    }

    @Override
    public List<MdmSyncLog> getSyncLogsByViewId(Long sourceViewId) {
        log.debug("查询同步日志, sourceViewId={}", sourceViewId);
        List<MdmSyncLog> list = mdmSourceViewDao.findSyncLogsByViewId(sourceViewId);
        return list != null ? list : Collections.emptyList();
    }

    @Override
    public Map<String, Object> previewSourceView(String sql, int limit) {
        log.info("预览源数据, limit={}", limit);
        long start = System.currentTimeMillis();
        List<LinkedHashMap<String, Object>> rows = mdmSourceViewDao.executeQueryLimited(sql, limit);
        List<String> columns = new ArrayList<>();
        if (rows != null && !rows.isEmpty()) {
            columns.addAll(rows.get(0).keySet());
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("columns", columns);
        result.put("rows", rows != null ? rows : Collections.emptyList());
        result.put("rowCount", rows != null ? rows.size() : 0);
        result.put("costMs", System.currentTimeMillis() - start);
        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> executeLoad(Long sourceViewId, String operator) {
        log.info("执行采集加载, sourceViewId={}, operator={}", sourceViewId, operator);
        long start = System.currentTimeMillis();
        MdmSourceView view = mdmSourceViewDao.findSourceViewById(sourceViewId);
        if (view == null) {
            throw new IllegalArgumentException("来源视图不存在: " + sourceViewId);
        }
        List<MdmFieldMapping> mappings = mdmSourceViewDao.findMappingsByViewId(sourceViewId);
        if (mappings == null || mappings.isEmpty()) {
            throw new IllegalStateException("该采集视图尚未配置字段映射，无法写入主数据");
        }

        List<LinkedHashMap<String, Object>> rows = mdmSourceViewDao.executeQuery(view.getSourceSql());
        int total = rows != null ? rows.size() : 0;
        int inserted = 0;
        int updated = 0;
        int failed = 0;

        for (LinkedHashMap<String, Object> row : rows == null ? new ArrayList<LinkedHashMap<String, Object>>() : rows) {
            try {
                // 按映射把来源列搬到目标字段
                String code = null;
                String name = null;
                Map<String, Object> attrs = new LinkedHashMap<>();
                for (MdmFieldMapping m : mappings) {
                    if (m.getSourceField() == null || m.getAttrCode() == null) {
                        continue;
                    }
                    Object v = row.get(m.getSourceField());
                    // 大小写不敏感兜底：Oracle 返回的列名可能是大写
                    if (v == null) {
                        for (Map.Entry<String, Object> e : row.entrySet()) {
                            if (e.getKey() != null && e.getKey().equalsIgnoreCase(m.getSourceField())) {
                                v = e.getValue();
                                break;
                            }
                        }
                    }
                    String val = v == null ? null : String.valueOf(v);
                    if ("recordCode".equalsIgnoreCase(m.getAttrCode())) {
                        code = val;
                    } else if ("recordName".equalsIgnoreCase(m.getAttrCode())) {
                        name = val;
                    } else {
                        attrs.put(m.getAttrCode(), v);
                    }
                }

                // 编码：优先用映射值；没有则由域编码规则生成
                if (code == null || code.trim().isEmpty()) {
                    code = mdmDomainService.generateCode(view.getDomainId());
                }
                if (name == null || name.trim().isEmpty()) {
                    name = code;
                }

                String attrsJson = objectMapper.writeValueAsString(attrs);

                MdmRecord exist = mdmRecordDao.findRecordByCode(code);
                if (exist != null) {
                    MdmRecord upd = new MdmRecord();
                    upd.setId(exist.getId());
                    upd.setDomainId(view.getDomainId());
                    upd.setRecordCode(code);
                    upd.setRecordName(name);
                    upd.setAttributesJson(attrsJson);
                    upd.setStatus(exist.getStatus() == null ? "ACTIVE" : exist.getStatus());
                    upd.setIsGolden(exist.getIsGolden() == null ? "N" : exist.getIsGolden());
                    upd.setSource(view.getViewName());
                    upd.setDataSource("COLLECT");
                    mdmRecordDao.updateRecord(upd);
                    updated++;
                } else {
                    MdmRecord ins = new MdmRecord();
                    ins.setDomainId(view.getDomainId());
                    ins.setRecordCode(code);
                    ins.setRecordName(name);
                    ins.setAttributesJson(attrsJson);
                    ins.setStatus("ACTIVE");
                    ins.setIsGolden("N");
                    ins.setSource(view.getViewName());
                    ins.setDataSource("COLLECT");
                    ins.setVersion(1);
                    mdmRecordDao.insertRecord(ins);
                    inserted++;
                }
            } catch (Exception e) {
                failed++;
                log.warn("采集单行失败, sourceViewId={}, 原因: {}", sourceViewId, e.getMessage());
            }
        }

        long cost = System.currentTimeMillis() - start;
        String status = failed > 0 ? "PARTIAL" : "SUCCESS";

        // 回写视图同步状态 + 记一条同步日志
        try {
            MdmSourceView st = new MdmSourceView();
            st.setId(sourceViewId);
            st.setLastSyncStatus(status);
            st.setLastSyncRowCount((long) (inserted + updated));
            mdmSourceViewDao.updateSyncStatus(st);
        } catch (Exception e) {
            log.warn("回写同步状态失败: {}", e.getMessage());
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("totalRows", total);
        result.put("insertedRows", inserted);
        result.put("updatedRows", updated);
        result.put("failedRows", failed);
        result.put("status", status);
        result.put("costMs", cost);

        // 记录同步日志（前端「同步日志」入口依赖它）
        try {
            MdmSyncLog syncLog = new MdmSyncLog();
            syncLog.setSourceViewId(sourceViewId);
            syncLog.setDomainId(view.getDomainId());
            syncLog.setSyncType("MANUAL");
            syncLog.setTotalRows((long) total);
            syncLog.setInsertedRows((long) inserted);
            syncLog.setUpdatedRows((long) updated);
            syncLog.setFailedRows((long) failed);
            syncLog.setStatus(status);
            syncLog.setOperator(operator);
            // 实体里这两个字段是 String，统一格式化成 yyyy-MM-dd HH:mm:ss
            java.text.SimpleDateFormat fmt = new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
            syncLog.setStartTime(fmt.format(new java.util.Date(start)));
            syncLog.setEndTime(fmt.format(new java.util.Date()));
            mdmSourceViewDao.insertSyncLog(syncLog);
        } catch (Exception e) {
            log.warn("记录同步日志失败: {}", e.getMessage());
        }

        log.info("采集完成, sourceViewId={}, 读取={}, 新增={}, 更新={}, 失败={}, 耗时={}ms",
                sourceViewId, total, inserted, updated, failed, cost);
        return result;
    }

}
