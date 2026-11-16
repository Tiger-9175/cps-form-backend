package avicit.form.datagovernance.service;

import avicit.form.datagovernance.annotation.AuditLog;
import avicit.form.datagovernance.common.DataGovernanceException;
import avicit.form.datagovernance.common.PageResult;
import avicit.form.datagovernance.dto.TableBusinessMetaSaveRequest;
import avicit.form.datagovernance.dto.TableLabelUpdateRequest;
import avicit.form.datagovernance.dao.AssetTagDao;
import avicit.form.datagovernance.dao.AssetTagRelationDao;
import avicit.form.datagovernance.dao.BusinessObjectDao;
import avicit.form.datagovernance.dao.BusinessObjectTableDao;
import avicit.form.datagovernance.dao.TableBusinessMetaDao;
import avicit.form.datagovernance.entity.AssetTag;
import avicit.form.datagovernance.entity.AssetTagRelation;
import avicit.form.datagovernance.entity.BusinessObjectTable;
import avicit.form.datagovernance.entity.TableBusinessMeta;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import com.baomidou.dynamic.datasource.annotation.DS;

/**
 * 表业务元数据服务
 */
@Service
@DS("lcqd")
public class TableBusinessMetaService {

    private static final Logger log = LoggerFactory.getLogger(TableBusinessMetaService.class);

    @Autowired
    private TableBusinessMetaDao tableBusinessMetaDao;

    /** 表名 → 业务对象反查（列表标签富化） */
    @Autowired
    private BusinessObjectTableDao businessObjectTableDao;

    @Autowired
    private AssetTagRelationDao assetTagRelationDao;

    @Autowired
    private AssetTagDao assetTagDao;

    /** 表级等级变更时同步到对应业务对象，避免两套等级不一致 */
    @Autowired
    private BusinessObjectDao businessObjectDao;

    /**
     * 获取表元数据详情（按表名）
     */
    public TableBusinessMeta getTableMetaDetail(String tableName) {
        log.debug("获取表元数据详情, tableName={}", tableName);
        return tableBusinessMetaDao.findByTableName(tableName);
    }

    /**
     * 获取表元数据详情（按主键ID）
     */
    public TableBusinessMeta getTableMetaDetailById(Long id) {
        log.debug("获取表元数据详情, id={}", id);
        return tableBusinessMetaDao.findById(id);
    }

    /**
     * 分页查询表元数据列表
     */
    public PageResult<TableBusinessMeta> getTableMetaList(Long domainId, String keyword, int pageNum, int pageSize) {
        log.debug("分页查询表元数据, domainId={}, keyword={}, pageNum={}, pageSize={}", domainId, keyword, pageNum, pageSize);

        List<TableBusinessMeta> pageData;
        int total;
        int offset = (pageNum - 1) * pageSize;

        TableBusinessMeta entity = new TableBusinessMeta();
        entity.setDomainId(domainId);
        entity.setKeyword(keyword);
        entity.setOffset(offset);
        entity.setLimit(pageSize);

        if (domainId != null && keyword != null && !keyword.isEmpty()) {
            pageData = tableBusinessMetaDao.findByDomainAndKeyword(entity);
            total = tableBusinessMetaDao.countByDomainAndKeyword(entity);
        } else if (domainId != null) {
            pageData = tableBusinessMetaDao.findByDomainIdPage(entity);
            total = tableBusinessMetaDao.countByDomainId(domainId);
        } else if (keyword != null && !keyword.isEmpty()) {
            pageData = tableBusinessMetaDao.searchPage(entity);
            total = tableBusinessMetaDao.countByKeyword(keyword);
        } else {
            // 性能优化 2026-10：原为 findAll() 取全表 + Java subList 内存分页
            // ⇒ 内网万表规模下会把整表拉进 JVM，且每次翻页重复拉取。
            // 现下推为 SQL 分页（findAllPage 的 SELECT 列与 ORDER BY 与 findAll 完全一致，
            // 保证本分支的返回结构不变）。
            pageData = tableBusinessMetaDao.findAllPage(entity);
            total = tableBusinessMetaDao.countAll();
        }

        List<TableBusinessMeta> rows = pageData != null ? pageData : new ArrayList<>();
        // 列表标签富化：标签挂在业务对象上，需按表名反查（一次 IN，无 N+1）
        enrichTags(rows);
        return new PageResult<>(rows, total, pageNum, pageSize);
    }

    /**
     * 为表元数据列表批量富化标签。
     *
     * <p>链路：TABLE_NAME → DG_BUSINESS_OBJECT_TABLE.BUSINESS_OBJECT_ID
     * → DG_ASSET_TAG_RELATION.TAG_ID → DG_ASSET_TAG。</p>
     *
     * <p>整个富化过程失败只告警，不影响列表主流程（标签为空不影响列表可用）。</p>
     *
     * @param list 当前页表元数据
     */
    private void enrichTags(List<TableBusinessMeta> list) {
        if (list == null || list.isEmpty()) return;
        Set<String> tableNames = new LinkedHashSet<>();
        for (TableBusinessMeta m : list) {
            if (m.getTableName() != null && !m.getTableName().trim().isEmpty()) {
                tableNames.add(m.getTableName().trim().toUpperCase());
            }
        }
        if (tableNames.isEmpty()) return;

        try {
            List<BusinessObjectTable> mappings = businessObjectTableDao.findByTableNames(new ArrayList<>(tableNames));
            if (mappings == null || mappings.isEmpty()) return;

            Map<String, List<Long>> boIdsByTable = new HashMap<>();
            Set<Long> allBoIds = new LinkedHashSet<>();
            for (BusinessObjectTable m : mappings) {
                if (m == null || m.getBusinessObjectId() == null) continue;
                String tn = m.getTableName() == null ? "" : m.getTableName().trim().toUpperCase();
                if (tn.isEmpty()) continue;
                boIdsByTable.computeIfAbsent(tn, k -> new ArrayList<>()).add(m.getBusinessObjectId());
                allBoIds.add(m.getBusinessObjectId());
            }
            if (allBoIds.isEmpty()) return;

            List<AssetTagRelation> relations = assetTagRelationDao.findByBusinessObjectIds(new ArrayList<>(allBoIds));
            if (relations == null || relations.isEmpty()) return;

            Map<Long, List<Long>> tagIdsByBo = new HashMap<>();
            Set<Long> allTagIds = new LinkedHashSet<>();
            for (AssetTagRelation r : relations) {
                if (r == null || r.getBusinessObjectId() == null || r.getTagId() == null) continue;
                tagIdsByBo.computeIfAbsent(r.getBusinessObjectId(), k -> new ArrayList<>()).add(r.getTagId());
                allTagIds.add(r.getTagId());
            }
            if (allTagIds.isEmpty()) return;

            Map<Long, AssetTag> tagMap = new HashMap<>();
            List<AssetTag> defs = assetTagDao.findByIds(new ArrayList<>(allTagIds));
            if (defs != null) {
                for (AssetTag t : defs) {
                    if (t != null && t.getId() != null) tagMap.put(t.getId(), t);
                }
            }
            if (tagMap.isEmpty()) return;

            for (TableBusinessMeta m : list) {
                String tn = m.getTableName() == null ? "" : m.getTableName().trim().toUpperCase();
                List<Long> boIds = boIdsByTable.get(tn);
                if (boIds == null) continue;
                Map<Long, AssetTag> merged = new LinkedHashMap<>();
                for (Long boId : boIds) {
                    for (Long tagId : tagIdsByBo.getOrDefault(boId, Collections.emptyList())) {
                        AssetTag def = tagMap.get(tagId);
                        if (def != null) merged.put(tagId, def);
                    }
                }
                m.setTags(new ArrayList<>(merged.values()));
            }
        } catch (Exception e) {
            log.warn("表元数据列表富化标签失败: {}", e.getMessage());
        }
    }

    /**
     * 元数据自动采集发现的新表 → 登记到业务元数据（P1-1）。
     *
     * <p>只插入不存在的表：已登记的表**不做任何覆盖**，避免自动采集冲掉人工维护的
     * 负责人 / 标签 / 资产等级。</p>
     *
     * @param tableNames 新发现的表名列表
     * @return 实际新增条数
     */
    @Transactional(rollbackFor = Exception.class)
    public int registerDiscoveredTables(List<String> tableNames) {
        if (tableNames == null || tableNames.isEmpty()) {
            return 0;
        }
        int created = 0;
        for (String tableName : tableNames) {
            if (tableName == null || tableName.trim().isEmpty()) {
                continue;
            }
            String tn = tableName.trim();
            try {
                if (tableBusinessMetaDao.findByTableName(tn) != null) {
                    continue;
                }
                TableBusinessMeta entity = new TableBusinessMeta();
                entity.setTableName(tn);
                entity.setDescription("元数据自动采集发现，待补充业务属性");
                entity.setOwnerDept("待认领");
                entity.setAssetLevel("NORMAL");
                tableBusinessMetaDao.insert(entity);
                created++;
            } catch (Exception e) {
                // 单表失败不阻断整批登记
                log.warn("自动登记表元数据失败: tableName={}, 原因: {}", tn, e.getMessage());
            }
        }
        if (created > 0) {
            log.info("元数据自动采集：新登记 {} 张表到业务元数据", created);
        }
        return created;
    }

    /**
     * 批量设置表元数据的资产等级（表级打标口径）。
     *
     * <p>单条 UPDATE + IN，避免逐行更新；等级统一转大写，与业务对象侧一致。</p>
     *
     * @param ids        表元数据主键列表
     * @param assetLevel 目标等级（CORE/IMPORTANT/NORMAL）
     * @return 受影响行数
     */
    @Transactional(rollbackFor = Exception.class)
    public int batchUpdateAssetLevel(List<Long> ids, String assetLevel) {
        if (ids == null || ids.isEmpty()) {
            throw new IllegalArgumentException("表元数据ID列表不能为空");
        }
        if (assetLevel == null || assetLevel.trim().isEmpty()) {
            throw new IllegalArgumentException("资产等级不能为空");
        }
        String level = assetLevel.trim().toUpperCase();
        int updated = tableBusinessMetaDao.batchUpdateAssetLevel(ids, level);
        // 双写：同表名的业务对象等级一并更新（否则资产目录/盘点仍显示旧等级）
        int synced = 0;
        try {
            synced = businessObjectDao.updateAssetLevelByTableMetaIds(ids, level);
        } catch (Exception e) {
            // 同步失败必须回滚整批，避免只改了一侧造成口径分裂
            log.error("同步资产等级到业务对象失败, ids={}, level={}, 原因: {}", ids, level, e.getMessage(), e);
            throw new DataGovernanceException("同步业务对象等级失败：" + e.getMessage(), e);
        }
        log.info("批量设置表元数据资产等级, 请求{}条, 表元数据{}条, 同步业务对象{}条, level={}",
                ids.size(), updated, synced, level);
        return updated;
    }

    /**
     * 保存表元数据（upsert）
     */
    // 先查后写（findByTableName → update/insert）需在同一事务内，
    // 配合 UK_TBM_TABLE_NAME 唯一索引，避免并发下同表插入重复行。
    @Transactional(rollbackFor = Exception.class)
    public void saveTableMeta(Map<String, Object> params) {
        log.info("保存表元数据, tableName={}", params.get("tableName"));
        TableBusinessMeta entity = new TableBusinessMeta();
        if (params.get("id") != null) {
            entity.setId(params.get("id") instanceof Number ? ((Number) params.get("id")).longValue() : Long.valueOf(String.valueOf(params.get("id"))));
        }
        entity.setTableName((String) params.get("tableName"));
        entity.setTableAlias((String) params.get("tableAlias"));
        if (params.get("domainId") != null) {
            entity.setDomainId(params.get("domainId") instanceof Number ? ((Number) params.get("domainId")).longValue() : Long.valueOf(String.valueOf(params.get("domainId"))));
        }
        entity.setDescription((String) params.get("description"));
        entity.setOwnerDept((String) params.get("ownerDept"));
        entity.setOwnerUser((String) params.get("ownerUser"));
        entity.setDataLevel((String) params.get("dataLevel"));
        entity.setDataVolume((String) params.get("dataVolume"));
        entity.setUpdateFrequency((String) params.get("updateFrequency"));
        entity.setBusinessTags((String) params.get("businessTags"));
        entity.setSensitiveLevel((String) params.get("sensitiveLevel"));
        // V5.0 三套标签体系字段（建模平台发布时回写）
        // 2026-09-12：资产分类 code 为空时强制清空 name ——
        //   code 与 name 是一对；若只清 code 而 name 残留，会出现「code 空 / name 有值」的不一致，
        //   而画像卡片以 assetCategoryName 判断与展示，于是"清空了却仍显示旧分类"。
        String accCode = (String) params.get("assetCategoryCode");
        String accName = (String) params.get("assetCategoryName");
        boolean accEmpty = accCode == null || accCode.trim().isEmpty();
        entity.setAssetCategoryCode(accEmpty ? null : accCode);
        entity.setAssetCategoryName(accEmpty ? null : accName);
        entity.setSecurityCategory((String) params.get("securityCategory"));
        entity.setSecurityLevel((String) params.get("securityLevel"));
        entity.setDomainPath((String) params.get("domainPath"));
        entity.setLayerType((String) params.get("layerType"));
        // V5.7 权责划分（业务 / IT / 数据）：未传（null）时 update SQL 走 <if> 跳过，保持原值
        entity.setBizOwnerDept((String) params.get("bizOwnerDept"));
        entity.setBizOwnerLeader((String) params.get("bizOwnerLeader"));
        entity.setBizOwnerUser((String) params.get("bizOwnerUser"));
        entity.setItOwnerDept((String) params.get("itOwnerDept"));
        entity.setItOwnerLeader((String) params.get("itOwnerLeader"));
        entity.setItOwnerUser((String) params.get("itOwnerUser"));
        entity.setDataOwnerDept((String) params.get("dataOwnerDept"));
        entity.setDataOwnerLeader((String) params.get("dataOwnerLeader"));

        TableBusinessMeta existing = tableBusinessMetaDao.findByTableName((String) params.get("tableName"));
        if (existing != null) {
            entity.setId(existing.getId());
            tableBusinessMetaDao.update(entity);
        } else {
            tableBusinessMetaDao.insert(entity);
        }

        // 域变更双写（2026-11-13）：
        // 三处展示同一份"数据架构"归属，但读的是两张不同的表——
        //   元数据工作台标签 / 配置与字典「关联数据资产」→ DG_TABLE_BUSINESS_META.DOMAIN_ID
        //   资产总览 / 资产目录的业务域列           → DG_BUSINESS_OBJECT.BUSINESS_DOMAIN_ID
        // 此前只写前者，后者不跟着变，表现为"只有资产总览不联动"（移出域尤其明显）。
        // 同步失败必须抛异常回滚整批，否则又回到两表不一致。
        try {
            int synced = businessObjectDao.syncDomainByBusinessCode(
                    entity.getTableName(), entity.getDomainId());
            log.debug("同步资产对象业务域, tableName={}, domainId={}, 影响={}",
                    entity.getTableName(), entity.getDomainId(), synced);
        } catch (Exception e) {
            log.error("同步资产对象业务域失败, tableName={}, domainId={}, 原因: {}",
                    entity.getTableName(), entity.getDomainId(), e.getMessage(), e);
            throw new DataGovernanceException("同步资产对象业务域失败：" + e.getMessage(), e);
        }
    }

    /**
     * 保存表元数据（DTO 入参重载，不带 path id）
     * <p>将 DTO 转 Map（仅当 DTO.id 非空时写入）后委托给 {@link #saveTableMeta(Map)}，
     * 保留原 Map 方法以兼容旧调用。适用于 createMeta 与 save 场景。</p>
     *
     * @param request 保存请求 DTO
     */
    // 内部 this.saveTableMeta(params) 属自调用，事务注解需在本方法上再生效一次
    @AuditLog(operationType = "UPDATE", detail = "保存表元数据（按表名 upsert）")
    @Transactional(rollbackFor = Exception.class)
    public void saveTableMeta(TableBusinessMetaSaveRequest request) {
        Map<String, Object> params = new HashMap<>();
        if (request.getId() != null) {
            params.put("id", request.getId());
        }
        params.put("tableName", request.getTableName());
        params.put("tableAlias", request.getTableAlias());
        params.put("domainId", request.getDomainId());
        params.put("description", request.getDescription());
        params.put("ownerDept", request.getOwnerDept());
        params.put("ownerUser", request.getOwnerUser());
        params.put("dataLevel", request.getDataLevel());
        params.put("dataVolume", request.getDataVolume());
        params.put("updateFrequency", request.getUpdateFrequency());
        params.put("businessTags", request.getBusinessTags());
        params.put("sensitiveLevel", request.getSensitiveLevel());
        params.put("rowCount", request.getRowCount());
        params.put("lastAccessTime", request.getLastAccessTime());
        params.put("accessCount", request.getAccessCount());
        params.put("businessName", request.getBusinessName());
        params.put("businessDesc", request.getBusinessDesc());
        // 2026-09-12 补：V5.0 三套标签体系字段
        // 原先这里漏传，而下游 update SQL 是全量赋值（无 <if> 保护），
        // 导致「元数据工作台」保存时把这 6 列静默清成 NULL。
        params.put("assetCategoryCode", request.getAssetCategoryCode());
        params.put("assetCategoryName", request.getAssetCategoryName());
        params.put("securityCategory", request.getSecurityCategory());
        params.put("securityLevel", request.getSecurityLevel());
        params.put("layerType", request.getLayerType());
        params.put("domainPath", request.getDomainPath());
        // V5.7 权责划分字段（业务 / IT / 数据）
        params.put("bizOwnerDept", request.getBizOwnerDept());
        params.put("bizOwnerLeader", request.getBizOwnerLeader());
        params.put("bizOwnerUser", request.getBizOwnerUser());
        params.put("itOwnerDept", request.getItOwnerDept());
        params.put("itOwnerLeader", request.getItOwnerLeader());
        params.put("itOwnerUser", request.getItOwnerUser());
        params.put("dataOwnerDept", request.getDataOwnerDept());
        params.put("dataOwnerLeader", request.getDataOwnerLeader());
        saveTableMeta(params);
    }

    /**
     * 保存表元数据（DTO 入参重载，带 path id）
     * <p>将 path id 与 DTO 字段合并为 Map（id 强制使用 path 值）后委托给 {@link #saveTableMeta(Map)}，
     * 保留原 Map 方法以兼容旧调用。适用于 updateMetaById 场景。</p>
     *
     * @param id      表元数据主键（来自 path）
     * @param request 保存请求 DTO
     */
    @AuditLog(operationType = "UPDATE", detail = "按ID更新表元数据")
    @Transactional(rollbackFor = Exception.class)
    public void saveTableMeta(Long id, TableBusinessMetaSaveRequest request) {
        Map<String, Object> params = new HashMap<>();
        params.put("id", id);
        params.put("tableName", request.getTableName());
        params.put("tableAlias", request.getTableAlias());
        params.put("domainId", request.getDomainId());
        params.put("description", request.getDescription());
        params.put("ownerDept", request.getOwnerDept());
        params.put("ownerUser", request.getOwnerUser());
        params.put("dataLevel", request.getDataLevel());
        params.put("dataVolume", request.getDataVolume());
        params.put("updateFrequency", request.getUpdateFrequency());
        params.put("businessTags", request.getBusinessTags());
        params.put("sensitiveLevel", request.getSensitiveLevel());
        params.put("rowCount", request.getRowCount());
        params.put("lastAccessTime", request.getLastAccessTime());
        params.put("accessCount", request.getAccessCount());
        params.put("businessName", request.getBusinessName());
        params.put("businessDesc", request.getBusinessDesc());
        // 2026-09-12 补：V5.0 三套标签体系字段
        // 原先这里漏传，而下游 update SQL 是全量赋值（无 <if> 保护），
        // 导致「元数据工作台」保存时把这 6 列静默清成 NULL。
        params.put("assetCategoryCode", request.getAssetCategoryCode());
        params.put("assetCategoryName", request.getAssetCategoryName());
        params.put("securityCategory", request.getSecurityCategory());
        params.put("securityLevel", request.getSecurityLevel());
        params.put("layerType", request.getLayerType());
        params.put("domainPath", request.getDomainPath());
        // V5.7 权责划分字段（业务 / IT / 数据）
        params.put("bizOwnerDept", request.getBizOwnerDept());
        params.put("bizOwnerLeader", request.getBizOwnerLeader());
        params.put("bizOwnerUser", request.getBizOwnerUser());
        params.put("itOwnerDept", request.getItOwnerDept());
        params.put("itOwnerLeader", request.getItOwnerLeader());
        params.put("itOwnerUser", request.getItOwnerUser());
        params.put("dataOwnerDept", request.getDataOwnerDept());
        params.put("dataOwnerLeader", request.getDataOwnerLeader());
        saveTableMeta(params);
    }

    /**
     * 批量保存表元数据
     */
    @AuditLog(operationType = "UPDATE", detail = "批量导入表元数据")
    @Transactional(rollbackFor = Exception.class)
    public void batchSaveTableMeta(List<Map<String, Object>> list) {
        log.info("批量保存表元数据, count={}", list.size());
        List<TableBusinessMeta> entities = new ArrayList<>();
        for (Map<String, Object> params : list) {
            TableBusinessMeta entity = new TableBusinessMeta();
            if (params.get("id") != null) {
                entity.setId(params.get("id") instanceof Number ? ((Number) params.get("id")).longValue() : Long.valueOf(String.valueOf(params.get("id"))));
            }
            entity.setTableName((String) params.get("tableName"));
            entity.setTableAlias((String) params.get("tableAlias"));
            if (params.get("domainId") != null) {
                entity.setDomainId(params.get("domainId") instanceof Number ? ((Number) params.get("domainId")).longValue() : Long.valueOf(String.valueOf(params.get("domainId"))));
            }
            entity.setDescription((String) params.get("description"));
            entity.setOwnerDept((String) params.get("ownerDept"));
            entity.setOwnerUser((String) params.get("ownerUser"));
            entity.setDataLevel((String) params.get("dataLevel"));
            entity.setDataVolume((String) params.get("dataVolume"));
            entity.setUpdateFrequency((String) params.get("updateFrequency"));
            entity.setBusinessTags((String) params.get("businessTags"));
            entity.setSensitiveLevel((String) params.get("sensitiveLevel"));
            entity.setAssetCategoryCode((String) params.get("assetCategoryCode"));
            entity.setAssetCategoryName((String) params.get("assetCategoryName"));
            entity.setSecurityCategory((String) params.get("securityCategory"));
            entity.setSecurityLevel((String) params.get("securityLevel"));
            entity.setDomainPath((String) params.get("domainPath"));
            entity.setLayerType((String) params.get("layerType"));
            entities.add(entity);
        }
        tableBusinessMetaDao.batchUpsert(entities);
    }

    /**
     * 删除表元数据
     */
    @AuditLog(operationType = "DELETE", detail = "删除表元数据")
    public void deleteTableMeta(Long id) {
        log.info("删除表元数据, id={}", id);
        tableBusinessMetaDao.delete(id);
    }

    // ====== V5.0 三套标签体系：标签回写通道 ======

    /**
     * 更新表标签（部分更新：未传入的标签组保持原值）
     *
     * <p>打标接力链统一回写方法：
     * 先查询当前表的标签数据，只更新 request 中不为 null 的字段，
     * 其他字段保持原值，确保各模块可以独立更新各自负责的标签组。</p>
     */
    @AuditLog(operationType = "UPDATE", detail = "更新表标签体系")
    public void updateLabels(Long id, TableLabelUpdateRequest request) {
        log.info("更新表标签, id={}, request={}", id, request);

        TableBusinessMeta current = tableBusinessMetaDao.findById(id);
        if (current == null) {
            throw new IllegalArgumentException("表元数据不存在，id=" + id);
        }

        TableBusinessMeta entity = new TableBusinessMeta();
        entity.setId(id);

        // 资产分类标签（GB/T 47949）
        if (request.getAssetCategoryCode() != null) {
            entity.setAssetCategoryCode(request.getAssetCategoryCode());
        }
        if (request.getAssetCategoryName() != null) {
            entity.setAssetCategoryName(request.getAssetCategoryName());
        }

        // 安全分类分级标签（GB/T 43697）
        if (request.getSecurityCategory() != null) {
            entity.setSecurityCategory(request.getSecurityCategory());
        }
        if (request.getSecurityLevel() != null) {
            entity.setSecurityLevel(request.getSecurityLevel());
        }

        // 业务归属标签
        if (request.getDomainId() != null) {
            entity.setDomainId(request.getDomainId());
        }
        if (request.getDomainPath() != null) {
            entity.setDomainPath(request.getDomainPath());
        }

        // 数仓分层
        if (request.getLayerType() != null) {
            entity.setLayerType(request.getLayerType());
        }

        tableBusinessMetaDao.updateLabels(entity);
    }
}
