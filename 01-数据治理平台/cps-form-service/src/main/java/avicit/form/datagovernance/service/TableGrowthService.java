package avicit.form.datagovernance.service;
import com.baomidou.dynamic.datasource.annotation.DS;

import avicit.form.datagovernance.common.EntityConvertUtil;
import avicit.form.datagovernance.dao.TableGrowthDao;
import avicit.form.datagovernance.dao.QualityCheckDao;
import avicit.form.datagovernance.entity.TableGrowth;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 数据量增长趋势服务
 * 提供快照采集、趋势查询、高增长预警等业务逻辑
 */
@Service
@DS("lcqd")
public class TableGrowthService {

    private static final Logger log = LoggerFactory.getLogger(TableGrowthService.class);

    @Autowired
    private TableGrowthDao tableGrowthDao;

    @Autowired
    private QualityCheckDao qualityCheckDao;

    @Autowired
    private org.springframework.jdbc.core.JdbcTemplate jdbcTemplate;

    /**
     * 采集全量表数据量快照。
     *
     * <p><b>行数来源（2026-09-11 修复）</b>：原实现直接取 {@code numRows}，但底层查询
     * （{@code getAllTablesWithTablespace}）当时并未返回该列，导致 1946 条快照的
     * {@code NUM_ROWS} 全部为 NULL —— 量级突变检查因此没有比较基准。</p>
     *
     * <p>现改为<b>实时 COUNT(*)</b>（用 OWNER 拼 schema，避免表空间名≠库名的陷阱），
     * 仅当 COUNT 失败（权限/表不存在）时回退到 {@code ALL_TABLES.NUM_ROWS} 统计值。
     * 取实时值而非统计信息，是因为量级突变检测对行数准确性敏感，统计信息可能过期。</p>
     *
     * @param operator 操作人
     * @return 采集结果（tableCount / snapshotTime / realtimeCount）
     */
    public Map<String, Object> collectSnapshot(String operator) {
        Map<String, Object> result = new HashMap<>();
        List<Map<String, Object>> allTables = EntityConvertUtil.toMapList(qualityCheckDao.getAllTablesWithTablespace(null));
        List<TableGrowth> snapshots = new ArrayList<>();
        int realtimeCount = 0;
        for (Map<String, Object> t : allTables) {
            String tableName = (String) t.get("tableName");
            if (tableName == null) {
                continue;
            }
            TableGrowth snap = new TableGrowth();
            snap.setTableName(tableName);
            snap.setTablespace((String) t.get("tablespace"));

            Long numRows = countRowsRealtime(t.get("ownerUser"), tableName);
            if (numRows != null) {
                realtimeCount++;
            } else {
                // 回退：统计信息（可能为 null 或过期）
                numRows = t.get("numRows") != null ? ((Number) t.get("numRows")).longValue() : null;
            }
            snap.setNumRows(numRows);
            snapshots.add(snap);
        }
        if (!snapshots.isEmpty()) {
            tableGrowthDao.batchInsert(snapshots);
        }
        result.put("tableCount", snapshots.size());
        result.put("realtimeCount", realtimeCount);
        result.put("snapshotTime", new Date());
        log.info("数据量快照采集完成, operator={}, 共 {} 张表（其中 {} 张为实时 COUNT）", operator, snapshots.size(), realtimeCount);
        return result;
    }

    /**
     * 实时统计表行数。
     *
     * @param ownerObj  表的 schema（OWNER）
     * @param tableName 表名
     * @return 行数；查询失败返回 null（由调用方回退统计信息）
     */
    private Long countRowsRealtime(Object ownerObj, String tableName) {
        String owner = ownerObj == null ? null : String.valueOf(ownerObj).trim();
        if (owner == null || owner.isEmpty()) {
            return null;
        }
        try {
            String query = "SELECT COUNT(*) AS CNT FROM " + owner.toUpperCase()
                    + ".\"" + tableName.toUpperCase() + "\"";
            List<Map<String, Object>> res = jdbcTemplate.queryForList(query);
            if (!res.isEmpty() && res.get(0).get("CNT") != null) {
                return ((Number) res.get(0).get("CNT")).longValue();
            }
        } catch (Exception e) {
            log.warn("实时统计行数失败 [{}].[{}]: {}", owner, tableName, e.getMessage());
        }
        return null;
    }

    /**
     * 查询指定表的增长趋势
     * @param tableName 表名
     * @param limit 返回记录数
     * @return 趋势数据列表
     */
    public List<TableGrowth> getTrend(String tableName, int limit) {
        return tableGrowthDao.findTrend(tableName, limit > 0 ? limit : 12);
    }

    /**
     * 查询高增长表
     * @param threshold 增长率阈值（百分比）
     * @param limit 返回记录数
     * @return 高增长表列表
     */
    public List<TableGrowth> getHighGrowth(double threshold, int limit) {
        return tableGrowthDao.findHighGrowth(threshold, limit > 0 ? limit : 20);
    }

    /**
     * 获取最近一次快照信息
     * @return 快照摘要（lastSnapshot + tableCount）
     */
    public TableGrowth getLatestSnapshot() {
        return tableGrowthDao.findLatestSnapshot();
    }
}
