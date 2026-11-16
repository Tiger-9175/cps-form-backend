package avicit.form.datagovernance.service;

import avicit.form.datagovernance.common.DataGovernanceException;
import avicit.form.datagovernance.common.PageResult;
import avicit.form.datagovernance.dto.AssetInventoryStatsVO;
import avicit.form.datagovernance.dao.AssetInventorySnapshotDao;
import avicit.form.datagovernance.dao.AssetOwnershipDao;
import avicit.form.datagovernance.dao.AssetTagRelationDao;
import avicit.form.datagovernance.dao.BusinessObjectDao;
import avicit.form.datagovernance.entity.AssetInventorySnapshot;
import avicit.form.datagovernance.entity.AssetTagRelation;
import avicit.form.datagovernance.entity.BusinessObject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import com.baomidou.dynamic.datasource.annotation.DS;

/**
 * 资产盘点 Service 实现
 *
 * <p>负责资产盘点的触发执行（生成快照）、实时统计概览与盘点快照分页查询。</p>
 *
 * <p><b>注入的 DAO</b>：{@link AssetInventorySnapshotDao}、{@link BusinessObjectDao}、
 * {@link AssetOwnershipDao}、{@link AssetTagRelationDao}。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-31
 */
@Service
@DS("lcqd")
public class AssetInventoryServiceImpl implements IAssetInventoryService {

    private static final Logger log = LoggerFactory.getLogger(AssetInventoryServiceImpl.class);

    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    @Autowired
    private AssetInventorySnapshotDao assetInventorySnapshotDao;

    @Autowired
    private BusinessObjectDao businessObjectDao;

    @Autowired
    private AssetOwnershipDao assetOwnershipDao;

    @Autowired
    private AssetTagRelationDao assetTagRelationDao;

    /**
     * 触发一次资产盘点（手动），生成盘点快照并返回
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public AssetInventorySnapshot runInventory() {
        log.info("触发资产盘点（手动）");
        AssetInventoryStatsVO stats = computeStats();
        String now = LocalDateTime.now().format(FMT);

        Map<String, Object> params = new HashMap<>();
        params.put("snapshotCode", "SNAPSHOT_" + System.currentTimeMillis());
        params.put("snapshotTime", now);
        params.put("totalCount", stats.getTotalCount());
        params.put("coreCount", stats.getCoreCount());
        params.put("importantCount", stats.getImportantCount());
        params.put("normalCount", stats.getNormalCount());
        params.put("pendingCount", stats.getPendingCount());
        params.put("taggedCount", stats.getTaggedCount());
        params.put("ownershipCount", stats.getOwnershipCount());
        params.put("avgQualityScore", stats.getAvgQualityScore());
        params.put("triggeredBy", "manual");
        params.put("snapshotDesc", "手动触发盘点");

        assetInventorySnapshotDao.insert(params);
        Long id = (Long) params.get("id");
        log.info("资产盘点完成，快照 id={}, totalCount={}", id, stats.getTotalCount());

        AssetInventorySnapshot snapshot = assetInventorySnapshotDao.findById(id);
        if (snapshot == null) {
            throw new DataGovernanceException("盘点快照生成失败: " + id);
        }
        return snapshot;
    }

    /**
     * 获取资产盘点统计概览（实时计算）
     */
    @Override
    public AssetInventoryStatsVO getStats() {
        return computeStats();
    }

    /**
     * 分页查询盘点快照列表
     */
    @Override
    public PageResult<AssetInventorySnapshot> getSnapshotList(Integer pageNum, Integer pageSize) {
        int pn = pageNum == null || pageNum < 1 ? 1 : pageNum;
        int ps = pageSize == null || pageSize < 1 ? 20 : pageSize;
        Map<String, Object> condition = new HashMap<>();
        int total = assetInventorySnapshotDao.selectCount(condition);
        int offset = (pn - 1) * ps;
        List<AssetInventorySnapshot> list = assetInventorySnapshotDao.selectPage(offset, ps, condition);
        return new PageResult<>(list, total, pn, ps);
    }

    // ==================== 私有方法 ====================

    /**
     * 实时计算资产盘点统计
     *
     * <p>已打标资产数通过对每个业务对象查询标签关联来判定（N+1 查询），
     * 适用于数据治理场景下资产规模可控的情况；如后续数据量增长，可在 DAO 层补充 count 接口优化。</p>
     */
    private AssetInventoryStatsVO computeStats() {
        List<BusinessObject> all = businessObjectDao.findAll();
        AssetInventoryStatsVO stats = new AssetInventoryStatsVO();
        long total = all.size();
        long core = 0;
        long important = 0;
        long normal = 0;
        long pending = 0;
        long tagged = 0;
        BigDecimal qualitySum = BigDecimal.ZERO;
        int qualityCount = 0;

        for (BusinessObject bo : all) {
            String level = bo.getAssetLevel();
            if (level == null || level.trim().isEmpty()) {
                pending++;
            } else if ("core".equalsIgnoreCase(level)) {
                core++;
            } else if ("important".equalsIgnoreCase(level)) {
                important++;
            } else if ("normal".equalsIgnoreCase(level)) {
                normal++;
            } else {
                pending++;
            }
            if (bo.getQualityScore() != null) {
                qualitySum = qualitySum.add(bo.getQualityScore());
                qualityCount++;
            }
            List<AssetTagRelation> rels = assetTagRelationDao.findByBusinessObjectId(bo.getId());
            if (rels != null && !rels.isEmpty()) {
                tagged++;
            }
        }

        long ownershipCount = assetOwnershipDao.selectCount(new HashMap<>());
        BigDecimal avgQuality = qualityCount > 0
                ? qualitySum.divide(BigDecimal.valueOf(qualityCount), 2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;

        stats.setTotalCount(total);
        stats.setCoreCount(core);
        stats.setImportantCount(important);
        stats.setNormalCount(normal);
        stats.setPendingCount(pending);
        stats.setTaggedCount(tagged);
        stats.setOwnershipCount(ownershipCount);
        stats.setAvgQualityScore(avgQuality);
        return stats;
    }
}
