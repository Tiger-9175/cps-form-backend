package avicit.form.datagovernance.service;

import avicit.form.datagovernance.common.DataGovernanceException;
import avicit.form.datagovernance.dao.AssetCategoryDao;
import avicit.form.datagovernance.dao.LabelDictAssetCategoryDao;
import avicit.form.datagovernance.dao.LabelDictLayerTypeDao;
import avicit.form.datagovernance.dao.LabelDictSecurityDao;
import avicit.form.datagovernance.dao.WarehouseLayerConfigDao;
import avicit.form.datagovernance.entity.AssetCategory;
import avicit.form.datagovernance.entity.LabelDictAssetCategory;
import avicit.form.datagovernance.entity.LabelDictLayerType;
import avicit.form.datagovernance.entity.LabelDictSecurity;
import avicit.form.datagovernance.entity.WarehouseLayerConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import com.baomidou.dynamic.datasource.annotation.DS;

/**
 * 标签字典管理服务
 *
 * <p>统一管理三套标签体系的字典数据：
 * <ul>
 *   <li>资产分类字典（LABEL_DICT_ASSET_CATEGORY，GB/T 47949）</li>
 *   <li>安全分级字典（LABEL_DICT_SECURITY，GB/T 43697，含分类+级别）</li>
 *   <li>数仓分层字典（LABEL_DICT_LAYER_TYPE）</li>
 * </ul></p>
 *
 * <p>供 TableMetaManageView 下拉选项动态加载，以及标签维护界面 CRUD。</p>
 *
 * @author datagovernance Team
 * @since 2026-08-01
 */
@Service
@DS("lcqd")
public class LabelDictService {

    private static final Logger log = LoggerFactory.getLogger(LabelDictService.class);

    @Autowired
    private LabelDictAssetCategoryDao assetCategoryDao;

    @Autowired
    private LabelDictSecurityDao securityDao;

    @Autowired
    private LabelDictLayerTypeDao layerTypeDao;

    /**
     * 资产分类权威表（ASSET_CATEGORY，GB/T 47949 三级目录树）
     * 2026-09-12 起作为 /options 的资产分类唯一来源
     */
    @Autowired
    private AssetCategoryDao assetCategoryTreeDao;

    /**
     * 数仓分层权威表（WAREHOUSE_LAYER_CONFIG，含前缀/主键/分区/存储/TTL 规范）
     * 2026-09-12 起作为 /options 的分层唯一来源
     */
    @Autowired
    private WarehouseLayerConfigDao warehouseLayerConfigDao;

    // ====== 资产分类 ======

    public List<LabelDictAssetCategory> getAllAssetCategories() {
        return assetCategoryDao.findAll();
    }

    public List<LabelDictAssetCategory> getEnabledAssetCategories() {
        return assetCategoryDao.findAllEnabled();
    }

    public void createAssetCategory(LabelDictAssetCategory entity) {
        log.info("新增资产分类, code={}, name={}", entity.getCode(), entity.getName());
        if (entity.getEnabled() == null) entity.setEnabled(1);
        if (entity.getSortOrder() == null) entity.setSortOrder(0);
        assetCategoryDao.insert(entity);
    }

    public void updateAssetCategory(LabelDictAssetCategory entity) {
        log.info("更新资产分类, id={}", entity.getId());
        assetCategoryDao.update(entity);
    }

    public void deleteAssetCategory(Long id) {
        log.info("删除资产分类, id={}", id);
        assetCategoryDao.delete(id);
    }

    // ====== 安全分级 ======

    public List<LabelDictSecurity> getAllSecurity() {
        return securityDao.findAll();
    }

    public List<LabelDictSecurity> getEnabledSecurity() {
        return securityDao.findAllEnabled();
    }

    public List<LabelDictSecurity> getSecurityByLevelType(String levelType) {
        return securityDao.findByLevelType(levelType);
    }

    public List<LabelDictSecurity> getSecurityLevelsByParent(String parentCode) {
        return securityDao.findByParentCode(parentCode);
    }

    public void createSecurity(LabelDictSecurity entity) {
        log.info("新增安全分级, code={}, type={}", entity.getCode(), entity.getLevelType());
        LabelDictSecurity exists = securityDao.findByCode(entity.getCode());
        if (exists != null) {
            throw new DataGovernanceException("编码已存在：" + entity.getCode());
        }
        if (entity.getEnabled() == null) entity.setEnabled(1);
        if (entity.getSortOrder() == null) entity.setSortOrder(0);
        securityDao.insert(entity);
    }

    public void updateSecurity(LabelDictSecurity entity) {
        log.info("更新安全分级, id={}", entity.getId());
        LabelDictSecurity exists = securityDao.findByCode(entity.getCode());
        if (exists != null && !exists.getId().equals(entity.getId())) {
            throw new DataGovernanceException("编码已存在：" + entity.getCode());
        }
        securityDao.update(entity);
    }

    public void deleteSecurity(Long id) {
        log.info("删除安全分级, id={}", id);
        securityDao.delete(id);
    }

    // ====== 数仓分层 ======

    public List<LabelDictLayerType> getAllLayerTypes() {
        return layerTypeDao.findAll();
    }

    public List<LabelDictLayerType> getEnabledLayerTypes() {
        return layerTypeDao.findAllEnabled();
    }

    public void createLayerType(LabelDictLayerType entity) {
        log.info("新增数仓分层, code={}, name={}", entity.getCode(), entity.getName());
        if (entity.getEnabled() == null) entity.setEnabled(1);
        if (entity.getSortOrder() == null) entity.setSortOrder(0);
        layerTypeDao.insert(entity);
    }

    public void updateLayerType(LabelDictLayerType entity) {
        log.info("更新数仓分层, id={}", entity.getId());
        layerTypeDao.update(entity);
    }

    public void deleteLayerType(Long id) {
        log.info("删除数仓分层, id={}", id);
        layerTypeDao.delete(id);
    }

    // ====== 统一加载接口（供 TableMetaManageView 一次性获取所有标签选项） ======

    /**
     * 获取所有启用的标签选项（一次性返回三套标签）
     *
     * <p>返回结构：
     * <pre>{
     *   assetCategories: [{code, name}],
     *   securityCategories: [{code, name}],
     *   securityLevels: { "PERSONAL_INFO": [{code, name}], ... },
     *   layerTypes: [{code, name}]
     * }</pre></p>
     */
    public Map<String, Object> getAllEnabledOptions() {
        Map<String, Object> result = new HashMap<>();

        // ===== 资产分类 =====
        // 2026-09-12 收敛：唯一权威来源 = ASSET_CATEGORY（GB/T 47949 三级目录树，配置页「资产分类目录」维护）
        //   原读 LABEL_DICT_ASSET_CATEGORY（扁平 5 条 AC-01..AC-05），与三级树的编码体系（STRUCT_CUSTOMER 等）
        //   完全不同，却写入同一字段 DG_TABLE_BUSINESS_META.ASSET_CATEGORY_CODE → 同一列会混存两套编码。
        //   LABEL_DICT_ASSET_CATEGORY 保留表（其 CRUD 接口已 @Deprecated），但不再作为打标选项来源。
        List<AssetCategory> assets = assetCategoryTreeDao.findAllEnabled();
        result.put("assetCategories", assets.stream()
                .map(a -> {
                    Map<String, Object> m = new HashMap<>();
                    m.put("code", a.getCode());
                    m.put("name", a.getName());
                    m.put("levelNum", a.getLevelNum());
                    m.put("parentId", a.getParentId());
                    return m;
                }).collect(Collectors.toList()));

        // 安全分类
        List<LabelDictSecurity> allSecurity = securityDao.findAllEnabled();
        List<LabelDictSecurity> categories = allSecurity.stream()
                .filter(s -> "CATEGORY".equals(s.getLevelType()))
                .collect(Collectors.toList());
        result.put("securityCategories", categories.stream()
                .map(s -> {
                    Map<String, Object> m = new HashMap<>();
                    m.put("code", s.getCode());
                    m.put("name", s.getName());
                    return m;
                }).collect(Collectors.toList()));

        // 安全级别（按 parentCode 分组）
        Map<String, List<Map<String, Object>>> securityLevels = new HashMap<>();
        for (LabelDictSecurity cat : categories) {
            List<Map<String, Object>> levels = allSecurity.stream()
                    .filter(s -> "LEVEL".equals(s.getLevelType()) && cat.getCode().equals(s.getParentCode()))
                    .map(s -> {
                        Map<String, Object> m = new HashMap<>();
                        m.put("code", s.getCode());
                        m.put("name", s.getName());
                        return m;
                    }).collect(Collectors.toList());
            securityLevels.put(cat.getCode(), levels);
        }
        result.put("securityLevels", securityLevels);

        // ===== 数仓分层 =====
        // 2026-09-12 收敛：唯一权威来源 = WAREHOUSE_LAYER_CONFIG（配置页「数仓分层架构」维护，含规范字段）
        //   原读 LABEL_DICT_LAYER_TYPE：code 与配置表一致，但中文名不一致
        //   （DWD 明细层 vs 明细事实层；DWS 汇总层 vs 公共汇总层；DIM 维度层 vs 公共维度层），
        //   导致同一编码在配置页与打标处显示两种叫法。现统一取配置表，保证同码同名。
        List<WarehouseLayerConfig> layers = warehouseLayerConfigDao.findAll();
        result.put("layerTypes", layers.stream()
                .filter(l -> l.getEnabled() == null || l.getEnabled() == 1)
                .map(l -> {
                    Map<String, Object> m = new HashMap<>();
                    m.put("code", l.getLayerCode());
                    m.put("name", l.getLayerName());
                    return m;
                }).collect(Collectors.toList()));

        return result;
    }
}
