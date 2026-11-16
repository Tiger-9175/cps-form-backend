package avicit.form.datagovernance.mdm.service;

import avicit.form.datagovernance.mdm.dao.MdmDomainDao;
import avicit.form.datagovernance.mdm.dao.MdmRecordDao;
import avicit.form.datagovernance.mdm.entity.MdmDomain;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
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
}
