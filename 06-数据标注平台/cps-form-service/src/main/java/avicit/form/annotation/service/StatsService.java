package avicit.form.annotation.service;

import com.baomidou.dynamic.datasource.annotation.DS;

import avicit.form.annotation.dao.StatsDao;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

/** 运营看板统计服务。 */
@DS("lcqd")
@Service("anstatsService")
public class StatsService {

    @Autowired
    private StatsDao statsDao;

    public Map<String, Object> overview() {
        return statsDao.selectOverview();
    }

    public List<Map<String, Object>> trend(Integer days) {
        int d = days == null || days < 1 ? 14 : Math.min(days, 90);
        return statsDao.selectTrend(d);
    }

    public List<Map<String, Object>> typeDistribution() {
        return statsDao.selectTypeDistribution();
    }

    public List<Map<String, Object>> topAnnotators(Integer limit) {
        int l = limit == null || limit < 1 ? 5 : Math.min(limit, 20);
        return statsDao.selectTopAnnotators(l);
    }

    public List<Map<String, Object>> taskStatus() {
        return statsDao.selectTaskStatus();
    }
}
