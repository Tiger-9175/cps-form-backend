package avicit.form.datagovernance.mdm.service;

import avicit.form.datagovernance.mdm.entity.MdmSourceView;
import avicit.form.datagovernance.mdm.entity.MdmFieldMapping;
import avicit.form.datagovernance.mdm.entity.MdmSyncLog;

import java.util.List;
import java.util.Map;

/**
 * MDM 源视图 Service 接口。
 * <p>
 * 负责源视图配置的 CRUD、字段映射管理、同步日志记录以及数据预览与全量抽取。
 * </p>
 *
 * @author OracleTrac Team
 * @since V4.0.0
 */
public interface MdmSourceViewService {

    /**
     * 根据ID获取源视图。
     */
    MdmSourceView getSourceView(Long id);

    /**
     * 根据域ID查询源视图列表。
     */
    List<MdmSourceView> listSourceViewsByDomain(Long domainId);

    /**
     * 查询全部源视图。
     */
    List<MdmSourceView> listAllSourceViews();

    /**
     * 创建源视图。
     */
    MdmSourceView createSourceView(MdmSourceView view);

    /**
     * 更新源视图。
     */
    MdmSourceView updateSourceView(MdmSourceView view);

    /**
     * 删除源视图。
     */
    void deleteSourceView(Long id);

    /**
     * 更新同步状态。
     */
    void updateSyncStatus(MdmSourceView view);

    /**
     * 根据源视图ID获取字段映射列表。
     */
    List<MdmFieldMapping> getMappingsByViewId(Long sourceViewId);

    /**
     * 保存字段映射（先删后插）。
     */
    void saveMappings(Long sourceViewId, List<MdmFieldMapping> mappings);

    /**
     * 插入同步日志。
     */
    void insertSyncLog(MdmSyncLog log);

    /**
     * 根据源视图ID查询同步日志。
     */
    List<MdmSyncLog> getSyncLogsByViewId(Long sourceViewId);

    /**
     * 预览源数据（执行原始 SQL，限制条数）。
     *
     * @param sql   采集 SQL
     * @param limit 预览条数上限
     * @return {columns, rows, rowCount, costMs}
     */
    Map<String, Object> previewSourceView(String sql, int limit);

    /**
     * 执行全量抽取。
     *
     * @param sourceViewId 源视图ID
     * @param operator     操作人
     * @return {totalRows, insertedRows, failedRows, status}
     */
    Map<String, Object> executeLoad(Long sourceViewId, String operator);
}
