package avicit.form.datagovernance.service;

import avicit.form.datagovernance.common.DataGovernanceException;
import avicit.form.datagovernance.dto.AssetBatchClassifyRequest;
import avicit.form.datagovernance.dao.AssetTagDao;
import avicit.form.datagovernance.dao.AssetTagRelationDao;
import avicit.form.datagovernance.dao.BusinessObjectDao;
import avicit.form.datagovernance.dao.TableBusinessMetaDao;
import avicit.form.datagovernance.entity.AssetTag;
import avicit.form.datagovernance.entity.BusinessObject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import com.baomidou.dynamic.datasource.annotation.DS;

/**
 * 资产分级打标 Service 实现
 *
 * <p>负责对业务对象的批量分级打标、标签列表查询、标签新增与删除。</p>
 *
 * <p><b>注入的 DAO</b>：{@link AssetTagDao}、{@link AssetTagRelationDao}、{@link BusinessObjectDao}。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-31
 */
@Service
@DS("lcqd")
public class AssetClassificationServiceImpl implements IAssetClassificationService {

    private static final Logger log = LoggerFactory.getLogger(AssetClassificationServiceImpl.class);

    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    @Autowired
    private AssetTagDao assetTagDao;

    @Autowired
    private AssetTagRelationDao assetTagRelationDao;

    @Autowired
    private BusinessObjectDao businessObjectDao;

    /** 分级打标反向同步：业务对象口径打标后，按表名回写元数据表等级（2026-11-13） */
    @Autowired
    private TableBusinessMetaDao tableBusinessMetaDao;

    /**
     * 批量分级打标
     *
     * <p>对指定业务对象列表设置资产分级，并可选地批量绑定标签关联。</p>
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public int batchApply(AssetBatchClassifyRequest request) {
        List<Long> businessObjectIds = request.getBusinessObjectIds();
        String assetLevel = request.getAssetLevel();
        log.info("批量分级打标, 对象数={}, assetLevel={}", businessObjectIds.size(), assetLevel);

        int success = 0;
        List<String> tableNames = new ArrayList<>();
        for (Long boId : businessObjectIds) {
            BusinessObject exist = businessObjectDao.findById(boId);
            if (exist == null) {
                log.warn("业务对象 {} 不存在，跳过", boId);
                continue;
            }
            Map<String, Object> params = new HashMap<>();
            params.put("id", boId);
            params.put("assetLevel", assetLevel);
            businessObjectDao.update(params);
            // 收集表名：用于反向同步元数据等级
            if (exist.getBusinessCode() != null && !exist.getBusinessCode().trim().isEmpty()) {
                tableNames.add(exist.getBusinessCode().trim());
            }
            success++;
        }

        // 反向同步：业务对象口径打标后，把等级回写表元数据。
        // 否则「元数据工作台」仍显示旧等级，而治理评分（读 DG_TABLE_BUSINESS_META.ASSET_LEVEL）
        // 与实际资产等级不一致 —— 两个口径分裂（2026-11-13 核实发现）。
        if (!tableNames.isEmpty()) {
            try {
                int synced = tableBusinessMetaDao.batchUpdateAssetLevelByTableNames(tableNames, assetLevel);
                log.info("分级打标反向同步元数据等级, 表数={}, 影响={}", tableNames.size(), synced);
            } catch (Exception e) {
                log.error("反向同步元数据等级失败: {}", e.getMessage(), e);
                throw new DataGovernanceException("同步表元数据等级失败：" + e.getMessage(), e);
            }
        }

        List<Long> tagIds = request.getTagIds();
        if (tagIds != null && !tagIds.isEmpty() && success > 0) {
            String now = LocalDateTime.now().format(FMT);
            List<Map<String, Object>> relList = new ArrayList<>();
            for (Long boId : businessObjectIds) {
                for (Long tagId : tagIds) {
                    Map<String, Object> rel = new HashMap<>();
                    rel.put("businessObjectId", boId);
                    rel.put("tagId", tagId);
                    rel.put("taggedTime", now);
                    relList.add(rel);
                }
            }
            assetTagRelationDao.batchInsert(relList);
            log.info("批量打标完成，关联记录数={}", relList.size());
        }
        return success;
    }

    /**
     * 获取标签列表（支持按类型筛选）
     */
    @Override
    public List<AssetTag> getTagsByType(String type) {
        if (type == null || type.trim().isEmpty()) {
            return assetTagDao.findAll();
        }
        return assetTagDao.findByType(type.trim());
    }

    /**
     * 新增标签
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public AssetTag addTag(AssetTag tag) {
        log.info("新增标签, tagName={}, tagType={}", tag.getTagName(), tag.getTagType());
        if (tag.getStatus() == null) {
            tag.setStatus("enabled");
        }
        Map<String, Object> params = new HashMap<>();
        params.put("tagName", tag.getTagName());
        params.put("tagCode", tag.getTagCode());
        params.put("tagType", tag.getTagType());
        params.put("tagColor", tag.getTagColor());
        params.put("description", tag.getDescription());
        params.put("parentId", tag.getParentId());
        params.put("sortOrder", tag.getSortOrder());
        params.put("status", tag.getStatus());
        assetTagDao.insert(params);
        Long id = (Long) params.get("id");
        tag.setId(id);
        log.info("新增标签成功, id={}", id);
        return tag;
    }

    /**
     * 删除标签
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean removeTag(Long id) {
        log.info("删除标签, id={}", id);
        AssetTag exist = assetTagDao.findById(id);
        if (exist == null) {
            log.warn("标签 {} 不存在，无法删除", id);
            return false;
        }
        assetTagDao.deleteById(id);
        return true;
    }
}
