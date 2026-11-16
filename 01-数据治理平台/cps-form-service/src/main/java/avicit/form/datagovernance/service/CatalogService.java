package avicit.form.datagovernance.service;

import avicit.form.datagovernance.dao.TableAccessStatsDao;
import avicit.form.datagovernance.dao.TableFavoriteDao;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import com.baomidou.dynamic.datasource.annotation.DS;

/**
 * 数据资产目录聚合服务
 * 提供资产统计概览、热门排行、标签云、访问记录等聚合查询
 * 核心查询委托给现有 DAO，不做重复开发
 *
 * @since V3.2.0
 */
@Service
@DS("lcqd")
public class CatalogService {

    @Autowired
    private TableAccessStatsDao tableAccessStatsDao;

    @Autowired
    private TableFavoriteDao tableFavoriteDao;

    /**
     * 获取热门表 TOP N（按热度分降序）
     */
    public List<Map<String, Object>> getPopularTables(int limit) {
        return tableAccessStatsDao.getPopularTables(limit);
    }

    /**
     * 获取资产统计概览
     * 返回：总表数、敏感表数、收藏表数、总收藏数、7日活跃数、7日访问次数
     */
    public Map<String, Object> getStats() {
        return tableAccessStatsDao.getStats();
    }

    /**
     * 获取标签云（所有已用的业务标签及使用频次）
     * 从数据库获取逗号分隔的标签字符串，在Java侧拆分并统计
     */
    public List<Map<String, Object>> getTags() {
        List<Map<String, Object>> rawRows = tableAccessStatsDao.getTags();
        Map<String, Integer> tagCount = new HashMap<>();

        for (Map<String, Object> row : rawRows) {
            Object tagsObj = row.values().iterator().next();
            if (tagsObj == null) continue;
            String tagsStr = tagsObj.toString().trim();
            if (tagsStr.isEmpty() || "N/A".equalsIgnoreCase(tagsStr)) continue;
            for (String tag : tagsStr.split(",")) {
                tag = tag.trim();
                if (!tag.isEmpty()) {
                    tagCount.merge(tag, 1, Integer::sum);
                }
            }
        }

        return tagCount.entrySet().stream()
                .sorted((a, b) -> {
                    int cmp = b.getValue().compareTo(a.getValue());
                    return cmp != 0 ? cmp : a.getKey().compareToIgnoreCase(b.getKey());
                })
                .map(e -> {
                    Map<String, Object> m = new HashMap<>();
                    m.put("tag", e.getKey());
                    m.put("count", e.getValue());
                    return m;
                })
                .collect(Collectors.toList());
    }

    /**
     * 异步记录一次资产访问
     * @param tableName 被访问的表名
     * @param userName 操作用户名
     * @param accessType 访问类型：SEARCH/VIEW/PREVIEW/SUBSCRIBE/FAVORITE
     */
    @Async
    public void recordAccess(String tableName, String userName, String accessType) {
        try {
            Map<String, Object> params = new HashMap<>();
            params.put("tableName", tableName);
            params.put("userName", userName);
            params.put("accessType", accessType);
            tableAccessStatsDao.insert(params);
        } catch (Exception ignored) {
            // 访问统计失败不影响主流程
        }
    }

    /**
     * 获取某表的收藏次数
     */
    public int getFavoriteCount(String tableName) {
        return tableFavoriteDao.countByTableName(tableName);
    }
}
