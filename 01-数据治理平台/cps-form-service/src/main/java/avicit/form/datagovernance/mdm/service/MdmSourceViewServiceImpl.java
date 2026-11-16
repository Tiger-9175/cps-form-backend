package avicit.form.datagovernance.mdm.service;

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
    public Map<String, Object> executeLoad(Long sourceViewId, String operator) {
        log.info("执行全量抽取, sourceViewId={}, operator={}", sourceViewId, operator);
        MdmSourceView view = mdmSourceViewDao.findSourceViewById(sourceViewId);
        if (view == null) {
            throw new IllegalArgumentException("源视图不存在: " + sourceViewId);
        }
        List<LinkedHashMap<String, Object>> rows = mdmSourceViewDao.executeQuery(view.getSourceSql());
        int total = rows != null ? rows.size() : 0;
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("totalRows", total);
        result.put("insertedRows", 0);
        result.put("failedRows", 0);
        result.put("status", "SUCCESS");
        return result;
    }
}
