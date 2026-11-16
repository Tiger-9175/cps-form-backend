package avicit.form.resultshare.service;

import avicit.form.resultshare.common.RequestContext;
import avicit.form.resultshare.common.ResultShareException;
import avicit.form.resultshare.dao.ResultRecordDao;
import avicit.form.resultshare.dao.ResultStatSnapshotDao;
import avicit.form.resultshare.dao.ResultSyncLogDao;
import avicit.form.resultshare.dto.ResultCockpitRecentItem;
import avicit.form.resultshare.dto.ResultCockpitResponse;
import avicit.form.resultshare.entity.ResultStatSnapshot;
import com.baomidou.dynamic.datasource.annotation.DS;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.locks.ReentrantLock;

/**
 * 成果概览 / 驾驶舱服务。
 *
 * <p>不做实时聚合：读预聚合快照（{@code RS_STAT_SNAPSHOT}），一次查询返回整页。</p>
 *
 * <h3>两条硬约束</h3>
 * <ul>
 *   <li><b>双视角同批</b>：一次刷新同时生成 BUSINESS 与 ADMIN，两者批次号一致，
 *       避免"业务端和管理端数字对不上"；</li>
 *   <li><b>口径唯一</b>：所有区块都从视图 {@code V_RS_RECORD_EFFECTIVE} 取数，
 *       {@code EFFECTIVE_TIME = NVL(PUBLISH_TIME, CREATE_TIME)}，
 *       因此「本年新增」与「月度趋势」在结构上不可能不一致。</li>
 * </ul>
 *
 * @author resultshare Team
 * @since 2026-11-03
 */
@Service
@DS("lcqd")
public class ResultCockpitService {

    /** 业务端视角：成果概览（不含待办/采集健康） */
    public static final String PERSPECTIVE_BUSINESS = "BUSINESS";

    /** 管理端视角：额外包含待发布 / 待完善 / 采集健康 */
    public static final String PERSPECTIVE_ADMIN = "ADMIN";

    /** 快照保留批次数 */
    private static final int KEEP_SNAPSHOTS = 3;

    /** 最近更新条数（前端固定行高 42px，10 条正好填满卡片） */
    private static final int RECENT_LIMIT = 10;

    /** 超过该小时数视为数据滞后 */
    private static final int STALE_HOURS = 24;

    /**
     * 快照自动过期时间（分钟）。
     *
     * <p>P0 没有定时任务，若只靠"首次访问生成"，管理员发布成果后概览会一直不变。
     * 这里用批次号里的时间戳判断：超过 30 分钟就在下次访问时自动重建，
     * 保证"改完数据最多等 30 分钟"，同时避免每次访问都全量聚合。</p>
     */
    private static final int REFRESH_TTL_MINUTES = 30;

    /** 采集异常统计窗口（天） */
    private static final int SYNC_FAIL_DAYS = 7;

    /** 刷新串行化（单实例足够；多实例由批次号天然互斥兜底） */
    private final ReentrantLock refreshLock = new ReentrantLock();

    /**
     * 快照失效标记的时间戳（0 = 无失效）。
     *
     * <p>成果状态变化时置为当前时间；若晚于当前快照的生成时间，下次访问即重建。</p>
     */
    private volatile long dirtySince = 0L;

    @Autowired
    private ResultStatSnapshotDao snapshotDao;

    @Autowired
    private ResultRecordDao recordDao;

    @Autowired
    private ResultSyncLogDao syncLogDao;

    @Autowired
    private PlatformTransactionManager transactionManager;

    // ==================== 读 ====================

    /**
     * 读取整页驾驶舱数据。
     *
     * <p>首次访问（从未生成过快照）时懒生成一次，避免打开就是空白页。</p>
     *
     * @param perspective BUSINESS / ADMIN，缺省 BUSINESS
     * @return 整页数据
     */
    public ResultCockpitResponse load(String perspective) {
        String p = normalizePerspective(perspective);
        assertReadable(p);

        String snapshotNo = snapshotDao.selectLatestSnapshotNo(p);
        if (snapshotNo == null || isExpired(snapshotNo) || isDirty(snapshotNo)) {
            try {
                // 懒重建走阻塞锁：并发访问时后者排队等结果，而不是报"正在刷新"
                rebuildBlocking();
                String latest = snapshotDao.selectLatestSnapshotNo(p);
                if (latest != null) {
                    snapshotNo = latest;
                }
            } catch (Exception e) {
                // 重建失败：有旧快照就沿用，没有才抛
                if (snapshotNo == null) {
                    throw new ResultShareException("概览数据生成失败: " + e.getMessage());
                }
            }
        }

        ResultCockpitResponse resp = new ResultCockpitResponse();
        resp.setPerspective(p);
        resp.setSnapshotNo(snapshotNo);

        if (snapshotNo != null) {
            List<ResultStatSnapshot> rows = snapshotDao.selectBySnapshot(p, snapshotNo);
            Map<String, List<ResultStatSnapshot>> blocks = new LinkedHashMap<String, List<ResultStatSnapshot>>();
            if (rows != null) {
                for (ResultStatSnapshot row : rows) {
                    List<ResultStatSnapshot> list = blocks.get(row.getBlockCode());
                    if (list == null) {
                        list = new ArrayList<ResultStatSnapshot>();
                        blocks.put(row.getBlockCode(), list);
                    }
                    list.add(row);
                }
                if (!rows.isEmpty()) {
                    String statTime = rows.get(0).getCreateTime();
                    resp.setStatTime(statTime);
                    Long age = hoursSince(statTime);
                    resp.setAgeHours(age);
                    resp.setStale(age != null && age.longValue() > STALE_HOURS);
                }
            }
            resp.setBlocks(blocks);
        }

        resp.setRecent(loadRecent(p));
        if (PERSPECTIVE_ADMIN.equals(p)) {
            resp.setSyncHealth(loadSyncHealth());
        }
        return resp;
    }

    /**
     * 手动刷新快照（管理端「刷新」按钮）。
     *
     * @param perspective 刷新后回读的视角
     * @return 刷新后的整页数据
     */
    public ResultCockpitResponse refresh(String perspective) {
        if (!RequestContext.isAdmin()) {
            throw new ResultShareException("您没有该操作权限");
        }
        rebuildNow();
        return load(perspective);
    }

    /**
     * 让快照失效：成果状态变化后调用，下次访问自动重建。
     *
     * <p>只打标记不立即重建——批量发布 500 条时不该触发 500 次全量聚合。
     * 用时间戳而非布尔量：重建过程中又有新变更时，不会被误清。</p>
     *
     * <p>注：内存标记，单实例部署有效；若将来多实例，需改为数据库标记。</p>
     */
    public void invalidate() {
        dirtySince = System.currentTimeMillis();
    }

    // ==================== 快照生成 ====================

    /** 手动刷新：抢不到锁直接告知，不排队 */
    private void rebuildNow() {
        if (!refreshLock.tryLock()) {
            throw new ResultShareException("正在刷新快照，请稍后再试");
        }
        try {
            doRebuild();
        } finally {
            refreshLock.unlock();
        }
    }

    /** 懒重建：排队等待，保证并发访问都能拿到结果 */
    private void rebuildBlocking() {
        refreshLock.lock();
        try {
            doRebuild();
        } finally {
            refreshLock.unlock();
        }
    }

    /**
     * 重建快照：同一事务内生成双视角 + 清理旧批次。
     */
    private void doRebuild() {
        final long startedAt = System.currentTimeMillis();
        final String snapshotNo = new SimpleDateFormat("yyyyMMddHHmmss").format(new Date());
        new TransactionTemplate(transactionManager).execute(status -> {
            generate(snapshotNo, PERSPECTIVE_BUSINESS);
            generate(snapshotNo, PERSPECTIVE_ADMIN);
            snapshotDao.deleteOlderThan(KEEP_SNAPSHOTS);
            return null;
        });
        // 重建期间没有新的失效标记，才清除脏标记；否则保留，下次继续重建
        if (dirtySince <= startedAt) {
            dirtySince = 0L;
        }
    }

    /**
     * 生成某一视角的全部区块。
     *
     * @param snapshotNo  批次号
     * @param perspective 视角
     */
    private void generate(String snapshotNo, String perspective) {
        // ★ 两个视角共用同一数据底座：只排除已删除，草稿/下架都计入。
        //
        //   早期业务端只统计 PUBLISHED，结果同一份数据在「成果维护」显示 3 条、
        //   在「成果概览」只显示 1 条，用户会认为概览算错了。
        //   「成果列表」本身也不按发布态过滤，因此这里保持一致。
        //   视角差异只体现在：管理端额外下发待办指标与采集健康。
        String status = null;
        snapshotDao.insertBlockKpi(snapshotNo, perspective, status);
        snapshotDao.insertBlockCategory(snapshotNo, perspective, status);
        snapshotDao.insertBlockYear(snapshotNo, perspective, status);
        snapshotDao.insertBlockOrg(snapshotNo, perspective, status);
        snapshotDao.insertBlockOwner(snapshotNo, perspective, status);
        snapshotDao.insertBlockTrend(snapshotNo, perspective, status);
        snapshotDao.insertBlockQuality(snapshotNo, perspective, status);
        snapshotDao.insertBlockSourceMix(snapshotNo, perspective, status);
    }

    // ==================== 实时区块 ====================

    private List<ResultCockpitRecentItem> loadRecent(String perspective) {
        // 与快照口径一致：最近更新也不按发布态过滤（否则草稿成果在概览里"查不到"）
        List<ResultCockpitRecentItem> list = recordDao.selectRecentForCockpit(null, RECENT_LIMIT);
        return list == null ? new ArrayList<ResultCockpitRecentItem>() : list;
    }

    private Map<String, Object> loadSyncHealth() {
        Map<String, Object> health = new LinkedHashMap<String, Object>();
        health.put("failedRecent", Integer.valueOf(syncLogDao.countFailedSince(SYNC_FAIL_DAYS)));
        health.put("lastSuccessTime", syncLogDao.selectLastSuccessTime());
        health.put("lastRunTime", syncLogDao.selectLastRunTime());
        health.put("failDays", Integer.valueOf(SYNC_FAIL_DAYS));
        return health;
    }

    // ==================== 辅助 ====================

    private static String normalizePerspective(String perspective) {
        if (perspective == null || perspective.trim().isEmpty()) {
            return PERSPECTIVE_BUSINESS;
        }
        String p = perspective.trim().toUpperCase();
        if (!PERSPECTIVE_BUSINESS.equals(p) && !PERSPECTIVE_ADMIN.equals(p)) {
            throw new ResultShareException("不支持的视角: " + perspective);
        }
        return p;
    }

    /** 管理视角需要管理员身份；业务视角人人可看 */
    private static void assertReadable(String perspective) {
        if (PERSPECTIVE_ADMIN.equals(perspective) && !RequestContext.isAdmin()) {
            throw new ResultShareException("您没有该操作权限");
        }
    }

    /**
     * 批次号（yyyyMMddHHmmss）是否已超过 {@link #REFRESH_TTL_MINUTES}。
     *
     * @param snapshotNo 批次号
     * @return 过期返回 true
     */
    /**
     * 快照是否已被「状态变更」标记为过期。
     *
     * @param snapshotNo 当前批次号
     * @return 需要重建返回 true
     */
    private boolean isDirty(String snapshotNo) {
        if (dirtySince == 0L || snapshotNo == null || snapshotNo.length() < 14) {
            return false;
        }
        try {
            Date d = new SimpleDateFormat("yyyyMMddHHmmss").parse(snapshotNo.substring(0, 14));
            return d.getTime() < dirtySince;
        } catch (ParseException e) {
            return true;
        }
    }

    private static boolean isExpired(String snapshotNo) {
        if (snapshotNo == null || snapshotNo.length() < 14) {
            return true;
        }
        try {
            Date d = new SimpleDateFormat("yyyyMMddHHmmss").parse(snapshotNo.substring(0, 14));
            return System.currentTimeMillis() - d.getTime() > REFRESH_TTL_MINUTES * 60L * 1000L;
        } catch (ParseException e) {
            return true;
        }
    }

    private static Long hoursSince(String text) {
        if (text == null || text.trim().isEmpty()) {
            return null;
        }
        try {
            Date d = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").parse(text.trim());
            long diff = System.currentTimeMillis() - d.getTime();
            return Long.valueOf(diff / 3600000L);
        } catch (ParseException e) {
            return null;
        }
    }
}
