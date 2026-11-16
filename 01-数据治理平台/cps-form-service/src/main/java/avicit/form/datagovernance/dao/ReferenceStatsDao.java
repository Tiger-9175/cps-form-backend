package avicit.form.datagovernance.dao;


import org.apache.ibatis.annotations.Mapper;

import java.util.List;
import java.util.Map;

/**
 * 参考数据统计分析数据访问接口
 *
 * <p>基于 REFERENCE_DICT / REFERENCE_VALUE / REFERENCE_MAPPING 三张表做真实聚合，
 * 支撑「参考数据管理 - 统计分析」的统计卡片、业务域柱状图、码值引用 Top10 与
 * 未引用码表清单。</p>
 *
 * @author datagovernance Team
 * @since 2026-08-19
 */
@Mapper
public interface ReferenceStatsDao {

    /** 码表总数 */
    int countDicts();

    /** 码值总数 */
    int countValues();

    /** 码值映射总数 */
    int countMappings();

    /** 本周变更数（码表 + 码值映射 近 7 天更新） */
    int countWeeklyChanges();

    /** 按业务域（系统）统计码表/码值数量 */
    List<Map<String, Object>> domainStats();

    /** 码值引用 Top10 */
    List<Map<String, Object>> topRefList();

    /** 未引用码表清单 */
    List<Map<String, Object>> unrefDictList();
}
