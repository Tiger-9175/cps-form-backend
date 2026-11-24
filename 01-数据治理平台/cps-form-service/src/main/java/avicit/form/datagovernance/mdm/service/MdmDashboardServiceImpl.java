package avicit.form.datagovernance.mdm.service;

import avicit.form.datagovernance.mdm.dao.MdmDashboardDao;
import avicit.form.datagovernance.mdm.dao.MdmDomainDao;
import avicit.form.datagovernance.mdm.dao.MdmRecordDao;
import avicit.form.datagovernance.mdm.entity.MdmDomain;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import com.baomidou.dynamic.datasource.annotation.DS;

/**
 * MDM 仪表盘 Service 实现。
 * <p>
 * 汇总主数据域、记录与黄金记录数量，供仪表盘展示。
 * </p>
 *
 * @author OracleTrac Team
 * @since V4.0.0
 */
@Service
@DS("lcqd")
public class MdmDashboardServiceImpl implements MdmDashboardService {

    private static final Logger log = LoggerFactory.getLogger(MdmDashboardServiceImpl.class);

    @Autowired
    private MdmDomainDao mdmDomainDao;

    @Autowired
    private MdmRecordDao mdmRecordDao;

    /** 驾驶舱聚合统计（2026-11-23） */
    @Autowired
    private MdmDashboardDao mdmDashboardDao;

    @Override
    public Map<String, Object> getSummary() {
        List<MdmDomain> domains = mdmDomainDao.findAllDomains(null);
        if (domains == null) {
            domains = new ArrayList<>();
        }

        int totalDomains = domains.size();
        int totalRecords = 0;
        int totalGolden = 0;
        List<Map<String, Object>> domainStats = new ArrayList<>();

        for (MdmDomain domain : domains) {
            Long domainId = domain.getId();
            int recordCount = mdmRecordDao.countAllRecordsByDomain(domainId);
            int goldenCount = mdmRecordDao.countGoldenRecordsByDomain(domainId);
            totalRecords += recordCount;
            totalGolden += goldenCount;

            Map<String, Object> stat = new HashMap<>();
            stat.put("domainId", domainId);
            stat.put("domainCode", domain.getDomainCode());
            stat.put("domainName", domain.getDomainName());
            stat.put("recordCount", recordCount);
            stat.put("goldenCount", goldenCount);
            domainStats.add(stat);
        }

        Map<String, Object> summary = new HashMap<>();
        summary.put("totalDomains", totalDomains);
        summary.put("totalRecords", totalRecords);
        summary.put("totalGolden", totalGolden);
        summary.put("domainStats", domainStats);

        log.debug("生成 MDM 仪表盘汇总: totalDomains={}, totalRecords={}, totalGolden={}",
                  totalDomains, totalRecords, totalGolden);
        return summary;
    }

    @Override
    public Map<String, Object> getCockpit() {
        Map<String, Object> out = new LinkedHashMap<>();

        // ---------- 1. 各域健康度（一条聚合 SQL 拿全量，避免 N+1） ----------
        List<Map<String, Object>> domainStats = mdmDashboardDao.countByDomain();
        if (domainStats == null) {
            domainStats = new ArrayList<>();
        }
        long totalRecords = 0;
        long totalGolden = 0;
        long totalFailed = 0;
        long totalCollected = 0;
        long totalManual = 0;
        for (Map<String, Object> d : domainStats) {
            long rc = longOf(d.get("recordCount"));
            long gc = longOf(d.get("goldenCount"));
            totalRecords += rc;
            totalGolden += gc;
            totalFailed += longOf(d.get("validationFailed"));
            totalCollected += longOf(d.get("collectedCount"));
            totalManual += longOf(d.get("manualCount"));
            d.put("goldenRate", rate(gc, rc));
        }

        // ---------- 2. 总览 ----------
        Map<String, Object> overview = new LinkedHashMap<>();
        overview.put("totalDomains", domainStats.size());
        overview.put("totalRecords", totalRecords);
        overview.put("totalGolden", totalGolden);
        overview.put("goldenRate", rate(totalGolden, totalRecords));
        overview.put("validationFailed", totalFailed);
        overview.put("collectedRecords", totalCollected);
        overview.put("manualRecords", totalManual);
        overview.put("collectRate", rate(totalCollected, totalRecords));
        out.put("overview", overview);

        // ---------- 3. 各域明细 ----------
        out.put("domainStats", domainStats);

        // ---------- 4. 数据来源分布 ----------
        List<Map<String, Object>> sources = mdmDashboardDao.countBySource();
        out.put("sourceDistribution", sources == null ? new ArrayList<>() : sources);

        // ---------- 5. 标签分布 ----------
        List<Map<String, Object>> tags = mdmDashboardDao.countByTag();
        out.put("tagDistribution", tags == null ? new ArrayList<>() : tags);

        // ---------- 6. 近 30 天趋势 ----------
        List<Map<String, Object>> trend = mdmDashboardDao.countByDay(30);
        out.put("trend", trend == null ? new ArrayList<>() : trend);

        // ---------- 7. 采集视图状态 ----------
        List<Map<String, Object>> views = mdmDashboardDao.listSourceViewStatus();
        if (views == null) {
            views = new ArrayList<>();
        }
        int abnormal = 0;
        for (Map<String, Object> v : views) {
            String st = v.get("lastSyncStatus") == null ? "" : String.valueOf(v.get("lastSyncStatus"));
            if ("FAIL".equalsIgnoreCase(st) || "ERROR".equalsIgnoreCase(st)) {
                abnormal++;
            }
        }
        overview.put("syncAbnormal", abnormal);
        out.put("sourceViews", views);

        log.debug("驾驶舱统计: 域={}, 记录={}, 黄金={}, 校验失败={}, 采集={}, 同步异常={}",
                overview.get("totalDomains"), totalRecords, totalGolden, totalFailed, totalCollected, abnormal);
        return out;
    }

    private double rate(long numerator, long denominator) {
        if (denominator <= 0) {
            return 0.0;
        }
        return Math.round(numerator * 1000.0 / denominator) / 10.0;
    }

    private long longOf(Object o) {
        if (o == null) {
            return 0L;
        }
        if (o instanceof Number) {
            return ((Number) o).longValue();
        }
        try {
            return Long.parseLong(String.valueOf(o).trim());
        } catch (NumberFormatException e) {
            return 0L;
        }
    }
}
