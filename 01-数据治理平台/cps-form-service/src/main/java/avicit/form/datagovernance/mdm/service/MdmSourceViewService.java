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

    /**
     * 查某采集视图的字段映射版本列表（2026-12-03）。
     *
     * <p>每次字段映射内容发生实际变更都会升版并留档，本方法返回历史版本供对比追溯。
     * 返回值不含 mappingsJson（CLOB），避免列表接口返回大字段；
     * 需要完整映射请用 {@link #getMappingVersion(Long, Integer)}。</p>
     *
     * @param sourceViewId 来源视图 ID
     * @return 版本列表，按版次倒序
     */
    java.util.List<avicit.form.datagovernance.mdm.entity.MdmMappingVersion>
            listMappingVersions(Long sourceViewId);

    /**
     * 查指定版次的完整映射配置（含 mappingsJson）。
     *
     * @param sourceViewId 来源视图 ID
     * @param versionNo    版次号
     * @return 版本快照，不存在返回 null
     */
    avicit.form.datagovernance.mdm.entity.MdmMappingVersion
            getMappingVersion(Long sourceViewId, Integer versionNo);
}
