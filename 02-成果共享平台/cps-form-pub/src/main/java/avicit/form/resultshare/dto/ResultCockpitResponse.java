package avicit.form.resultshare.dto;

import avicit.form.resultshare.entity.ResultStatSnapshot;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 成果概览 / 驾驶舱整页响应（一次请求拿全）。
 *
 * <p>区块统一为 {@code Map<BLOCK_CODE, List<行>>}，新增区块不必改接口。</p>
 *
 * @author resultshare Team
 * @since 2026-11-03
 */
public class ResultCockpitResponse implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 视角：BUSINESS / ADMIN */
    private String perspective;

    /** 快照批次号；无快照时为 null */
    private String snapshotNo;

    /** 数据截至（快照生成时间） */
    private String statTime;

    /** 快照距今小时数；null = 无快照 */
    private Long ageHours;

    /** 数据是否滞后（超过 24 小时未刷新） */
    private boolean stale;

    /** 各区块数据 */
    private Map<String, List<ResultStatSnapshot>> blocks = new LinkedHashMap<String, List<ResultStatSnapshot>>();

    /** 最近更新（实时，Top N） */
    private List<ResultCockpitRecentItem> recent = new ArrayList<ResultCockpitRecentItem>();

    /** 采集健康（实时，仅 ADMIN）：failedRecent / lastSuccessTime / lastRunTime */
    private Map<String, Object> syncHealth;

    public String getPerspective() {
        return perspective;
    }

    public void setPerspective(String perspective) {
        this.perspective = perspective;
    }

    public String getSnapshotNo() {
        return snapshotNo;
    }

    public void setSnapshotNo(String snapshotNo) {
        this.snapshotNo = snapshotNo;
    }

    public String getStatTime() {
        return statTime;
    }

    public void setStatTime(String statTime) {
        this.statTime = statTime;
    }

    public Long getAgeHours() {
        return ageHours;
    }

    public void setAgeHours(Long ageHours) {
        this.ageHours = ageHours;
    }

    public boolean isStale() {
        return stale;
    }

    public void setStale(boolean stale) {
        this.stale = stale;
    }

    public Map<String, List<ResultStatSnapshot>> getBlocks() {
        return blocks;
    }

    public void setBlocks(Map<String, List<ResultStatSnapshot>> blocks) {
        this.blocks = blocks;
    }

    public List<ResultCockpitRecentItem> getRecent() {
        return recent;
    }

    public void setRecent(List<ResultCockpitRecentItem> recent) {
        this.recent = recent;
    }

    public Map<String, Object> getSyncHealth() {
        return syncHealth;
    }

    public void setSyncHealth(Map<String, Object> syncHealth) {
        this.syncHealth = syncHealth;
    }
}
