package avicit.form.datagovernance.service;

import avicit.form.datagovernance.dao.ReferenceStatsDao;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import com.baomidou.dynamic.datasource.annotation.DS;

/**
 * 参考数据统计分析服务
 *
 * <p>聚合码表 / 码值 / 码值映射三张真实业务表，输出统计卡片、业务域柱状图、
 * 码值引用 Top10 与未引用码表清单。</p>
 *
 * @author datagovernance Team
 * @since 2026-08-19
 */
@Service
@DS("lcqd")
public class ReferenceStatsService {

    @Autowired
    private ReferenceStatsDao statsDao;

    /** 查询统计分析概览 */
    public Map<String, Object> getOverview() {
        Map<String, Object> stats = new LinkedHashMap<>();
        stats.put("totalDicts", statsDao.countDicts());
        stats.put("totalValues", statsDao.countValues());
        stats.put("totalMappings", statsDao.countMappings());
        stats.put("weeklyChanges", statsDao.countWeeklyChanges());

        Map<String, Object> overview = new LinkedHashMap<>();
        overview.put("stats", stats);
        overview.put("domainStats", statsDao.domainStats());
        overview.put("topRefList", withRank(statsDao.topRefList()));
        overview.put("unrefDictList", statsDao.unrefDictList());
        return overview;
    }

    private List<Map<String, Object>> withRank(List<Map<String, Object>> rows) {
        List<Map<String, Object>> result = new ArrayList<>();
        int rank = 0;
        for (Map<String, Object> row : rows) {
            Map<String, Object> copy = new LinkedHashMap<>(row);
            copy.put("rank", ++rank);
            copy.put("refCount", toInt(copy.get("refCount")));
            copy.put("systemCount", toInt(copy.get("systemCount")));
            result.add(copy);
        }
        return result;
    }

    private int toInt(Object o) {
        if (o == null) {
            return 0;
        }
        if (o instanceof Number) {
            return ((Number) o).intValue();
        }
        try {
            return Integer.parseInt(o.toString());
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}
