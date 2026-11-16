package avicit.form.datagovernance.service;

import avicit.form.datagovernance.common.DataGovernanceException;
import avicit.form.datagovernance.common.PageResult;
import avicit.form.datagovernance.dto.Asset360ViewVO;
import avicit.form.datagovernance.dto.BusinessObjectCreateRequest;
import avicit.form.datagovernance.dto.BusinessObjectResponse;
import avicit.form.datagovernance.dto.BusinessObjectUpdateRequest;
import avicit.form.datagovernance.dao.BusinessObjectApiDao;
import avicit.form.datagovernance.dao.BusinessObjectDao;
import avicit.form.datagovernance.dao.BusinessObjectTableDao;
import avicit.form.datagovernance.dao.AssetOwnershipDao;
import avicit.form.datagovernance.dao.AssetTagDao;
import avicit.form.datagovernance.dao.AssetTagRelationDao;
import avicit.form.datagovernance.entity.AssetOwnership;
import avicit.form.datagovernance.entity.AssetTag;
import avicit.form.datagovernance.entity.AssetTagRelation;
import avicit.form.datagovernance.entity.BusinessObject;
import avicit.form.datagovernance.entity.BusinessObjectApi;
import avicit.form.datagovernance.entity.BusinessObjectTable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import com.baomidou.dynamic.datasource.annotation.DS;

/**
 * 业务对象 Service 实现
 *
 * <p>资产目录核心 Service 实现，负责业务对象的 CRUD、详情聚合、资产 360° 视图组装、
 * 管理端列表分页与业务端目录分页查询。</p>
 *
 * <p><b>注入的 DAO</b>：{@link BusinessObjectDao}、{@link BusinessObjectTableDao}、
 * {@link BusinessObjectApiDao}、{@link AssetTagRelationDao}。</p>
 *
 * <p><b>说明</b>：业务对象详情中的标签列表由 {@link AssetTagRelationDao} 查询关联记录后转换为
 * {@link AssetTag}（仅填充 id=tagId）；标签元数据（名称/颜色等）的富化由
 * {@link AssetClassificationServiceImpl} 负责，保持标签定义与业务对象关注点分离。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-31
 */
@Service
@DS("lcqd")
public class BusinessObjectServiceImpl implements IBusinessObjectService {

    private static final Logger log = LoggerFactory.getLogger(BusinessObjectServiceImpl.class);

    @Autowired
    private BusinessObjectDao businessObjectDao;

    @Autowired
    private BusinessObjectTableDao businessObjectTableDao;

    @Autowired
    private BusinessObjectApiDao businessObjectApiDao;

    @Autowired
    private AssetTagRelationDao assetTagRelationDao;

    /** 标签定义（详情页富化 tagName/tagColor/tagType） */
    @Autowired
    private AssetTagDao assetTagDao;

    /** 权属登记（详情页提供 归属部门名称 / 认领状态） */
    @Autowired
    private AssetOwnershipDao assetOwnershipDao;

    /** 资产 360 四维摘要统计（质量/安全/血缘/使用，按表名聚合） */
    @Autowired
    private org.springframework.jdbc.core.JdbcTemplate jdbcTemplate;

    /**
     * 新增业务对象
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public BusinessObjectResponse create(BusinessObjectCreateRequest request) {
        log.info("新增业务对象, businessName={}, businessCode={}", request.getBusinessName(), request.getBusinessCode());
        Map<String, Object> params = convertCreateToMap(request);
        if (params.get("status") == null) {
            params.put("status", "draft");
        }
        if (params.get("assetLevel") == null) {
            params.put("assetLevel", "normal");
        }
        businessObjectDao.insert(params);
        Long id = (Long) params.get("id");
        log.info("新增业务对象成功, id={}", id);
        return getDetail(id);
    }

    /**
     * 更新业务对象
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(Long id, BusinessObjectUpdateRequest request) {
        log.info("更新业务对象, id={}", id);
        BusinessObject exist = businessObjectDao.findById(id);
        if (exist == null) {
            throw new DataGovernanceException("业务对象不存在: " + id);
        }
        Map<String, Object> params = convertUpdateToMap(id, request);
        businessObjectDao.update(params);
    }

    /**
     * 删除业务对象（级联清理关联的映射表、映射API、标签关联）
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean delete(Long id) {
        log.info("删除业务对象, id={}", id);
        BusinessObject exist = businessObjectDao.findById(id);
        if (exist == null) {
            log.warn("业务对象 {} 不存在，无法删除", id);
            return false;
        }
        businessObjectDao.deleteById(id);
        businessObjectTableDao.deleteByBusinessObjectId(id);
        businessObjectApiDao.deleteByBusinessObjectId(id);
        assetTagRelationDao.deleteByBusinessObjectId(id);
        return true;
    }

    /**
     * 获取业务对象详情（聚合映射表、映射API、标签关联）
     */
    @Override
    public BusinessObjectResponse getDetail(Long id) {
        BusinessObject bo = businessObjectDao.findById(id);
        if (bo == null) {
            throw new DataGovernanceException("业务对象不存在: " + id);
        }
        return toResponse(bo);
    }

    /**
     * 获取资产 360° 视图
     *
     * <p>聚合基本信息、关联标签、映射表、映射API；
     * 质量/安全/血缘/使用统计等摘要数据来源于其它治理模块，本实现不进行跨模块拼装，
     * 相关摘要对象保留为 null，由前端按需异步加载或后续模块接入时补全。</p>
     */
    @Override
    public Asset360ViewVO getAsset360(Long id) {
        BusinessObject bo = businessObjectDao.findById(id);
        if (bo == null) {
            throw new DataGovernanceException("业务对象不存在: " + id);
        }
        Asset360ViewVO vo = new Asset360ViewVO();
        vo.setId(bo.getId());
        vo.setBusinessName(bo.getBusinessName());
        vo.setBusinessCode(bo.getBusinessCode());
        vo.setBusinessDomainId(bo.getBusinessDomainId());
        vo.setBusinessDefinition(bo.getBusinessDefinition());
        vo.setApplicableScenarios(bo.getApplicableScenarios());
        vo.setAssetLevel(bo.getAssetLevel());
        vo.setStatus(bo.getStatus());
        vo.setQualityScore(bo.getQualityScore());
        vo.setTrustScore(bo.getTrustScore());
        vo.setVisitCount(bo.getVisitCount());
        vo.setLastVisitTime(bo.getLastVisitTime());
        vo.setLastUpdatedTime(bo.getLastUpdatedTime());

        vo.setTags(convertRelationsToTags(assetTagRelationDao.findByBusinessObjectId(id)));
        List<BusinessObjectTable> mappedTables = businessObjectTableDao.findByBusinessObjectId(id);
        vo.setMappedTables(mappedTables);
        vo.setMappedApis(businessObjectApiDao.findByBusinessObjectId(id));

        // ===== 资产 360 四维摘要（2026-11-07，P1-3）=====
        // 以「关联物理表名」为锚聚合质量/安全/血缘/使用四类信息。
        // 统计失败一律返回 null 并在日志告警，绝不返回 0 冒充“健康”。
        List<String> tableNames = distinctUpperTableNames(mappedTables);
        vo.setQualitySummary(buildQualitySummary(bo, tableNames));
        vo.setSecuritySummary(buildSecuritySummary(tableNames));
        vo.setLineageSummary(buildLineageSummary(tableNames));
        vo.setUsageStats(buildUsageStats(bo, tableNames));
        return vo;
    }

    /**
     * 业务端目录分页查询
     */
    @Override
    public PageResult<BusinessObject> catalogQuery(Long domainId, String level, Long tagId,
                                                   String keyword, Integer pageNum, Integer pageSize) {
        int pn = pageNum == null || pageNum < 1 ? 1 : pageNum;
        int ps = pageSize == null || pageSize < 1 ? 20 : pageSize;
        Map<String, Object> condition = new HashMap<>();
        if (domainId != null) {
            condition.put("businessDomainId", domainId);
        }
        if (level != null && !level.trim().isEmpty()) {
            condition.put("assetLevel", level.trim());
        }
        if (keyword != null && !keyword.trim().isEmpty()) {
            condition.put("businessName", keyword.trim());
        }

        // 按标签筛选：DAO 不支持 ids 列表条件，先取候选业务对象ID再内存过滤分页
        if (tagId != null) {
            List<AssetTagRelation> relations = assetTagRelationDao.findByTagId(tagId);
            Set<Long> taggedIds = relations.stream()
                    .map(AssetTagRelation::getBusinessObjectId)
                    .collect(Collectors.toSet());
            if (taggedIds.isEmpty()) {
                return new PageResult<>(Collections.emptyList(), 0, pn, ps);
            }
            List<BusinessObject> all = businessObjectDao.findByCondition(condition);
            List<BusinessObject> filtered = all.stream()
                    .filter(bo -> taggedIds.contains(bo.getId()))
                    .collect(Collectors.toList());
            PageResult<BusinessObject> taggedPage = paginateInMemory(filtered, pn, ps);
            enrichTags(taggedPage.getItems());
            return taggedPage;
        }

        int total = businessObjectDao.selectCount(condition);
        int offset = (pn - 1) * ps;
        List<BusinessObject> list = businessObjectDao.selectPage(offset, ps, condition);
        enrichTags(list);
        return new PageResult<>(list, total, pn, ps);
    }

    /**
     * 为业务对象列表批量富化标签（两次 IN 查询，与页容量无关）。
     *
     * <p>用途：资产检索的打分、打标页（业务对象口径）的标签列。
     * 失败只告警，不影响列表主流程。</p>
     *
     * @param list 当前页业务对象
     */
    private void enrichTags(List<BusinessObject> list) {
        if (list == null || list.isEmpty()) return;
        Set<Long> ids = new LinkedHashSet<>();
        for (BusinessObject bo : list) {
            if (bo != null && bo.getId() != null) ids.add(bo.getId());
        }
        if (ids.isEmpty()) return;
        try {
            List<AssetTagRelation> relations = assetTagRelationDao.findByBusinessObjectIds(new ArrayList<>(ids));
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

            for (BusinessObject bo : list) {
                if (bo == null || bo.getId() == null) continue;
                List<Long> tids = tagIdsByBo.get(bo.getId());
                if (tids == null) continue;
                Map<Long, AssetTag> merged = new LinkedHashMap<>();
                for (Long tid : tids) {
                    AssetTag def = tagMap.get(tid);
                    if (def != null) merged.put(tid, def);
                }
                bo.setTags(new ArrayList<>(merged.values()));
            }
        } catch (Exception e) {
            log.warn("业务对象列表富化标签失败: {}", e.getMessage());
        }
    }

    /**
     * 管理端列表分页查询
     */
    @Override
    public PageResult<BusinessObject> list(String keyword, Long domainId, String assetLevel,
                                          String status, Integer pageNum, Integer pageSize) {
        int pn = pageNum == null || pageNum < 1 ? 1 : pageNum;
        int ps = pageSize == null || pageSize < 1 ? 20 : pageSize;
        Map<String, Object> condition = new HashMap<>();
        if (keyword != null && !keyword.trim().isEmpty()) {
            condition.put("businessName", keyword.trim());
        }
        if (domainId != null) {
            condition.put("businessDomainId", domainId);
        }
        if (assetLevel != null && !assetLevel.trim().isEmpty()) {
            condition.put("assetLevel", assetLevel.trim());
        }
        if (status != null && !status.trim().isEmpty()) {
            condition.put("status", status.trim());
        }
        int total = businessObjectDao.selectCount(condition);
        int offset = (pn - 1) * ps;
        List<BusinessObject> list = businessObjectDao.selectPage(offset, ps, condition);
        return new PageResult<>(list, total, pn, ps);
    }

    // ==================== 私有转换方法 ====================

    /**
     * 将新增 DTO 转换为 DAO 参数 Map
     */
    private Map<String, Object> convertCreateToMap(BusinessObjectCreateRequest request) {
        Map<String, Object> params = new HashMap<>();
        params.put("businessName", request.getBusinessName());
        params.put("businessCode", request.getBusinessCode());
        params.put("businessDomainId", request.getBusinessDomainId());
        params.put("businessDefinition", request.getBusinessDefinition());
        params.put("applicableScenarios", request.getApplicableScenarios());
        params.put("ownerDeptId", request.getOwnerDeptId());
        params.put("ownerUserId", request.getOwnerUserId());
        params.put("ownerUserName", request.getOwnerUserName());
        params.put("stewardUserId", request.getStewardUserId());
        params.put("itSupportUserId", request.getItSupportUserId());
        params.put("assetLevel", request.getAssetLevel());
        params.put("status", request.getStatus());
        return params;
    }

    /**
     * 将更新 DTO 转换为 DAO 参数 Map（含 path id）
     */
    private Map<String, Object> convertUpdateToMap(Long id, BusinessObjectUpdateRequest request) {
        Map<String, Object> params = new HashMap<>();
        params.put("id", id);
        params.put("businessName", request.getBusinessName());
        params.put("businessCode", request.getBusinessCode());
        params.put("businessDomainId", request.getBusinessDomainId());
        params.put("businessDefinition", request.getBusinessDefinition());
        params.put("applicableScenarios", request.getApplicableScenarios());
        params.put("ownerDeptId", request.getOwnerDeptId());
        params.put("ownerUserId", request.getOwnerUserId());
        params.put("ownerUserName", request.getOwnerUserName());
        params.put("stewardUserId", request.getStewardUserId());
        params.put("itSupportUserId", request.getItSupportUserId());
        params.put("assetLevel", request.getAssetLevel());
        params.put("status", request.getStatus());
        return params;
    }

    /**
     * 将实体转换为响应 DTO（聚合映射表、映射API、标签关联）
     */
    private BusinessObjectResponse toResponse(BusinessObject bo) {
        BusinessObjectResponse resp = new BusinessObjectResponse();
        resp.setId(bo.getId());
        resp.setCreateTime(bo.getCreateTime());
        resp.setUpdateTime(bo.getUpdateTime());
        resp.setCreateBy(bo.getCreateBy());
        resp.setUpdateBy(bo.getUpdateBy());
        resp.setBusinessName(bo.getBusinessName());
        resp.setBusinessCode(bo.getBusinessCode());
        resp.setBusinessDomainId(bo.getBusinessDomainId());
        resp.setBusinessDefinition(bo.getBusinessDefinition());
        resp.setApplicableScenarios(bo.getApplicableScenarios());
        resp.setOwnerDeptId(bo.getOwnerDeptId());
        resp.setOwnerUserId(bo.getOwnerUserId());
        resp.setOwnerUserName(bo.getOwnerUserName());
        resp.setStewardUserId(bo.getStewardUserId());
        resp.setItSupportUserId(bo.getItSupportUserId());
        resp.setAssetLevel(bo.getAssetLevel());
        resp.setStatus(bo.getStatus());
        resp.setVisitCount(bo.getVisitCount());
        resp.setQualityScore(bo.getQualityScore());
        resp.setTrustScore(bo.getTrustScore());
        resp.setLastVisitTime(bo.getLastVisitTime());
        resp.setLastUpdatedTime(bo.getLastUpdatedTime());

        // ===== P0-1 详情契约补全（2026-11-07）=====
        resp.setDomainName(bo.getDomainName());
        resp.setPublishStatus(bo.getStatus() == null ? null : bo.getStatus().toUpperCase());

        List<BusinessObjectTable> mappedTables = businessObjectTableDao.findByBusinessObjectId(bo.getId());
        List<BusinessObjectApi> mappedApis = businessObjectApiDao.findByBusinessObjectId(bo.getId());
        resp.setMappedTables(mappedTables);
        resp.setMappedApis(mappedApis);
        resp.setTableCount(mappedTables == null ? 0 : mappedTables.size());
        resp.setApiCount(mappedApis == null ? 0 : mappedApis.size());

        resp.setTags(convertRelationsToTags(assetTagRelationDao.findByBusinessObjectId(bo.getId())));

        // 权属：归属部门名称 + 认领状态（无记录按「未认领」处理）
        AssetOwnership ownership = null;
        try {
            ownership = assetOwnershipDao.findByBusinessObjectId(bo.getId());
        } catch (Exception e) {
            log.warn("查询权属信息失败, businessObjectId={}, 原因: {}", bo.getId(), e.getMessage());
        }
        if (ownership != null) {
            resp.setOwnerDeptName(ownership.getHoldingDeptName());
        }
        String ownershipStatus = ownership != null ? ownership.getOwnershipStatus() : null;
        resp.setOwnershipStatus(ownershipStatus == null || ownershipStatus.trim().isEmpty()
                ? "UNCLAIMED" : ownershipStatus.trim().toUpperCase());

        // 数据管家姓名：暂无数据来源（二期按 owner 同方案补冗余列），
        // 此处显式置 null，由前端显示 "-"，不用用户ID冒充姓名。
        resp.setStewardUserName(null);
        return resp;
    }

    // ==================== 资产 360 四维摘要（P1-3，2026-11-07）====================

    /** 关联物理表名去重转大写 —— 资产 360 各维度的聚合锚点 */
    private List<String> distinctUpperTableNames(List<BusinessObjectTable> tables) {
        List<String> names = new ArrayList<>();
        if (tables == null || tables.isEmpty()) {
            return names;
        }
        Set<String> seen = new java.util.LinkedHashSet<>();
        for (BusinessObjectTable t : tables) {
            if (t == null || t.getTableName() == null) continue;
            String up = t.getTableName().trim().toUpperCase();
            if (!up.isEmpty() && seen.add(up)) names.add(up);
        }
        return names;
    }

    /** 生成 n 个逗号分隔的 ? 占位符 */
    private String placeholders(int n) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < n; i++) {
            if (i > 0) sb.append(',');
            sb.append('?');
        }
        return sb.toString();
    }

    /**
     * 按表名列表执行 COUNT 统计。
     *
     * <p>失败返回 null 而不是 0：0 会被前端解读为“没有问题”，掩盖表缺失或字段变更。</p>
     */
    private Integer countByTables(String sqlTemplate, List<String> tables) {
        if (tables == null || tables.isEmpty()) return 0;
        try {
            String sql = String.format(sqlTemplate, placeholders(tables.size()));
            Integer v = jdbcTemplate.queryForObject(sql, Integer.class, tables.toArray());
            return v == null ? 0 : v;
        } catch (Exception e) {
            log.warn("资产 360 统计失败（返回 null 而非 0）: {}, 原因: {}", sqlTemplate, e.getMessage());
            return null;
        }
    }

    /** 质量摘要：问题数按表名统计；规则数/通过率无可靠来源，保持 null */
    private Asset360ViewVO.QualitySummary buildQualitySummary(BusinessObject bo, List<String> tables) {
        Asset360ViewVO.QualitySummary s = new Asset360ViewVO.QualitySummary();
        s.setOverallScore(bo.getQualityScore());
        if (tables.isEmpty()) {
            s.setIssueCount(0);
            return s;
        }
        s.setIssueCount(countByTables(
                "SELECT COUNT(*) FROM DG_QUALITY_ISSUE WHERE STATUS = 'OPEN' AND UPPER(TABLE_NAME) IN (%s)", tables));
        return s;
    }

    /** 安全摘要：安全等级取元数据表；风险数按表名；脱敏策略按等级匹配 */
    private Asset360ViewVO.SecuritySummary buildSecuritySummary(List<String> tables) {
        Asset360ViewVO.SecuritySummary s = new Asset360ViewVO.SecuritySummary();
        String level = null;
        if (!tables.isEmpty()) {
            try {
                List<String> levels = jdbcTemplate.queryForList(
                        "SELECT SECURITY_LEVEL FROM DG_TABLE_BUSINESS_META WHERE UPPER(TABLE_NAME) IN ("
                                + placeholders(tables.size()) + ") AND SECURITY_LEVEL IS NOT NULL"
                                + " ORDER BY ID ASC",
                        String.class, tables.toArray());
                if (levels != null && !levels.isEmpty()) {
                    level = levels.get(0);
                }
            } catch (Exception e) {
                log.warn("资产 360 安全等级查询失败: {}", e.getMessage());
            }
            s.setRiskCount(countByTables(
                    "SELECT COUNT(*) FROM DATA_SECURITY_RISK WHERE STATUS != 'RESOLVED' AND UPPER(TABLE_NAME) IN (%s)",
                    tables));
        }
        s.setSecurityLevel(level);
        if (level != null && !level.trim().isEmpty()) {
            try {
                Integer mask = jdbcTemplate.queryForObject(
                        "SELECT COUNT(*) FROM DG_DATA_MASK_POLICY WHERE ENABLED = 'Y' AND GRADE_CODE = ?",
                        Integer.class, level.trim());
                s.setMaskPolicyCount(mask == null ? 0 : mask);
            } catch (Exception e) {
                log.warn("资产 360 脱敏策略查询失败: {}", e.getMessage());
            }
        }
        return s;
    }

    /** 血缘摘要：字段级上下游（DG_COLUMN_LINEAGE）+ 表级已审批关系 */
    private Asset360ViewVO.LineageSummary buildLineageSummary(List<String> tables) {
        Asset360ViewVO.LineageSummary s = new Asset360ViewVO.LineageSummary();
        if (tables.isEmpty()) {
            s.setUpstreamCount(0);
            s.setDownstreamCount(0);
            s.setTableRelationCount(0);
            return s;
        }
        s.setUpstreamCount(countByTables(
                "SELECT COUNT(DISTINCT PARENT_TABLE) FROM DG_COLUMN_LINEAGE WHERE UPPER(CHILD_TABLE) IN (%s)", tables));
        s.setDownstreamCount(countByTables(
                "SELECT COUNT(DISTINCT CHILD_TABLE) FROM DG_COLUMN_LINEAGE WHERE UPPER(PARENT_TABLE) IN (%s)", tables));

        try {
            String in = placeholders(tables.size());
            String sql = "SELECT COUNT(*) FROM DG_TABLE_RELATION_CONFIG WHERE status = 'APPROVED' "
                    + "AND (UPPER(parent_table) IN (" + in + ") OR UPPER(child_table) IN (" + in + "))";
            List<String> params = new ArrayList<>(tables);
            params.addAll(tables);
            Integer v = jdbcTemplate.queryForObject(sql, Integer.class, params.toArray());
            s.setTableRelationCount(v == null ? 0 : v);
        } catch (Exception e) {
            log.warn("资产 360 表级关系统计失败: {}", e.getMessage());
        }
        return s;
    }

    /** 使用摘要：访问量取资产字段，收藏数按表名；API 调用/订阅无数据源保持 null */
    private Asset360ViewVO.UsageStats buildUsageStats(BusinessObject bo, List<String> tables) {
        Asset360ViewVO.UsageStats u = new Asset360ViewVO.UsageStats();
        u.setVisitCount(bo.getVisitCount());
        if (tables.isEmpty()) {
            u.setFavoriteCount(0);
            return u;
        }
        u.setFavoriteCount(countByTables(
                "SELECT COUNT(*) FROM DG_TABLE_FAVORITE WHERE UPPER(TABLE_NAME) IN (%s)", tables));
        return u;
    }

    /**
     * 将标签关联列表转换为标签列表（P0-1 起富化标签名称/颜色/类型）。
     *
     * <p>原实现只填 id → 前端标签渲染为空白。现按 tagId 批量查 DG_ASSET_TAG
     * （一次 IN 查询，无 N+1），关联指向已删除标签时丢弃并告警。</p>
     */
    private List<AssetTag> convertRelationsToTags(List<AssetTagRelation> relations) {
        if (relations == null || relations.isEmpty()) {
            return Collections.emptyList();
        }
        // 去重，保持稳定顺序
        Set<Long> idSet = new java.util.LinkedHashSet<>();
        for (AssetTagRelation rel : relations) {
            if (rel != null && rel.getTagId() != null) {
                idSet.add(rel.getTagId());
            }
        }
        if (idSet.isEmpty()) {
            return Collections.emptyList();
        }

        Map<Long, AssetTag> tagMap = new HashMap<>();
        try {
            List<AssetTag> defs = assetTagDao.findByIds(new ArrayList<>(idSet));
            if (defs != null) {
                for (AssetTag def : defs) {
                    if (def != null && def.getId() != null) {
                        tagMap.put(def.getId(), def);
                    }
                }
            }
        } catch (Exception e) {
            // 标签定义查询失败不应导致详情接口 500：降级为无标签，并留下告警
            log.warn("批量查询标签定义失败, ids={}, 原因: {}", idSet, e.getMessage());
            return Collections.emptyList();
        }

        List<AssetTag> tags = new ArrayList<>(idSet.size());
        for (Long tagId : idSet) {
            AssetTag def = tagMap.get(tagId);
            if (def == null) {
                log.warn("标签关联指向不存在的标签定义, tagId={}", tagId);
                continue;
            }
            tags.add(def);
        }
        return tags;
    }

    /**
     * 业务对象统计概览（资产目录 / 资产盘点的统计卡片）。
     *
     * <p>统计口径：totalCount 总数、publishedCount 已发布、core/important/normal 各分级、
     * claimedCount 已指派负责人。STATUS/ASSET_LEVEL 在库中大小写不统一，SQL 内已用 UPPER 归一。</p>
     */
    @Override
    public Map<String, Object> countStats() {
        Map<String, Object> stats = businessObjectDao.countStats();
        return stats != null ? stats : new HashMap<>();
    }

    /**
     * 统一资产搜索（P1-4）：名称/编码/定义/场景/标签名/关联表名多字段匹配。
     *
     * <p>与 catalogQuery 的区别：catalogQuery 只按 businessName 模糊匹配；
     * 本方法把标签名与关联物理表名也纳入检索，并支持等级/状态过滤。</p>
     */
    @Override
    public PageResult<BusinessObject> searchAssets(String keyword, Long domainId, String assetLevel,
                                                   String status, Integer pageNum, Integer pageSize) {
        int pn = pageNum == null || pageNum < 1 ? 1 : pageNum;
        int ps = pageSize == null || pageSize < 1 ? 20 : pageSize;
        String kw = keyword == null || keyword.trim().isEmpty() ? null : keyword.trim();
        String level = assetLevel == null || assetLevel.trim().isEmpty() ? null : assetLevel.trim();
        String st = status == null || status.trim().isEmpty() ? null : status.trim();

        int total = businessObjectDao.countSearchAssets(kw, domainId, level, st);
        List<BusinessObject> list = businessObjectDao.searchAssets(kw, domainId, level, st, (pn - 1) * ps, ps);
        // 搜索结果同样富化标签（列表页展示 + 前端已按 tagName 参与排序/展示）
        enrichTags(list);
        return new PageResult<>(list != null ? list : new ArrayList<>(), total, pn, ps);
    }

    /**
     * 内存分页（用于标签筛选等无法直接 SQL 分页的场景）
     */
    private <T> PageResult<T> paginateInMemory(List<T> all, int pageNum, int pageSize) {
        int total = all.size();
        int offset = (pageNum - 1) * pageSize;
        List<T> page;
        if (offset >= total) {
            page = Collections.emptyList();
        } else {
            int toIndex = Math.min(offset + pageSize, total);
            page = new ArrayList<>(all.subList(offset, toIndex));
        }
        return new PageResult<>(page, total, pageNum, pageSize);
    }

    // ======================================================================
    //  P0：表元数据 → 业务对象 同步（2026-11-13）
    //  解决的问题：元数据表有 616 条已登记的表，资产目录读的业务对象表是 0 条，
    //  两者之间没有任何自动建档通道，导致资产目录（目录/盘点/运营/检索）全空。
    // ======================================================================
    @Override
    public Map<String, Object> syncAssetsFromTableMeta(boolean dryRun) {
        Map<String, Object> result = new LinkedHashMap<>();
        List<Map<String, Object>> metas;
        try {
            metas = businessObjectDao.findMetaForAssetSync();
        } catch (Exception e) {
            log.warn("[P0] 表元数据查询失败: {}", e.getMessage());
            result.put("error", "表元数据查询失败：" + e.getMessage());
            return result;
        }
        if (metas == null) metas = Collections.emptyList();

        int created = 0, updated = 0, skipped = 0, failed = 0;
        for (Map<String, Object> meta : metas) {
            String tableName = trimOf(meta.get("TABLE_NAME"));
            if (tableName == null) {
                skipped++;
                continue;
            }
            String alias = trimOf(meta.get("TABLE_ALIAS"));
            String desc = trimOf(meta.get("DESCRIPTION"));
            String level = trimOf(meta.get("ASSET_LEVEL"));
            Long domainId = longOf(meta.get("DOMAIN_ID"));

            try {
                BusinessObject existing = businessObjectDao.findByBusinessCode(tableName);
                if (existing == null) {
                    if (!dryRun) {
                        Map<String, Object> p = new HashMap<>();
                        p.put("businessCode", tableName);
                        // 中文名优先用表别名；没有则退化为物理表名，避免列表里一片空白
                        p.put("businessName", alias != null ? alias : tableName);
                        p.put("businessDomainId", domainId);
                        p.put("businessDefinition", desc);
                        p.put("assetLevel", level != null ? level : "NORMAL");
                        p.put("status", "DRAFT");
                        p.put("createBy", "SYSTEM_SYNC");
                        businessObjectDao.insert(p);
                    }
                    created++;
                } else {
                    // 只更新「元数据侧有明确值且与资产侧不同」的字段，
                    // 不覆盖人工维护的负责人/状态/质量分/访问量
                    Map<String, Object> p = new HashMap<>();
                    p.put("id", existing.getId());
                    boolean changed = false;
                    if (alias != null && !alias.equals(existing.getBusinessName())) {
                        p.put("businessName", alias);
                        changed = true;
                    }
                    if (domainId != null && !domainId.equals(existing.getBusinessDomainId())) {
                        p.put("businessDomainId", domainId);
                        changed = true;
                    }
                    if (level != null && !level.equals(existing.getAssetLevel())) {
                        p.put("assetLevel", level);
                        changed = true;
                    }
                    if (changed) {
                        if (!dryRun) {
                            p.put("updateBy", "SYSTEM_SYNC");
                            businessObjectDao.update(p);
                        }
                        updated++;
                    } else {
                        skipped++;
                    }
                }
            } catch (Exception e) {
                failed++;
                log.warn("[P0] 同步资产失败 {}: {}", tableName, e.getMessage());
            }
        }

        result.put("dryRun", dryRun);
        result.put("metaTotal", metas.size());
        result.put("created", created);
        result.put("updated", updated);
        result.put("skipped", skipped);
        result.put("failed", failed);
        log.info("[P0] 元数据→资产同步: dryRun={}, 元数据={}, 新建={}, 更新={}, 跳过={}, 失败={}",
                dryRun, metas.size(), created, updated, skipped, failed);
        return result;
    }

    /** 取值转字符串，去空白；空返回 null */
    private String trimOf(Object o) {
        if (o == null) return null;
        String s = String.valueOf(o).trim();
        return s.isEmpty() ? null : s;
    }

    /** 取值转 Long，兼容 Number 与字符串 */
    private Long longOf(Object o) {
        if (o == null) return null;
        if (o instanceof Number) return ((Number) o).longValue();
        try {
            return Long.valueOf(String.valueOf(o).trim());
        } catch (Exception e) {
            return null;
        }
    }
}
