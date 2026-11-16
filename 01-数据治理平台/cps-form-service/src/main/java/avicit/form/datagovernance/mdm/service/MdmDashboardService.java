package avicit.form.datagovernance.mdm.service;

import java.util.Map;

/**
 * MDM 仪表盘 Service 接口。
 * <p>
 * 提供主数据域、记录、黄金记录的统计汇总能力。
 * </p>
 *
 * @author OracleTrac Team
 * @since V4.0.0
 */
public interface MdmDashboardService {

    /**
     * 获取 MDM 仪表盘汇总统计。
     *
     * @return 汇总结构 {totalDomains, totalRecords, totalGolden, domainStats:[{domainId, domainCode, domainName, recordCount, goldenCount}]}
     */
    Map<String, Object> getSummary();
}
