package avicit.form.datagovernance.service;

import avicit.form.datagovernance.common.PageResult;
import avicit.form.datagovernance.dao.AssetLifecycleEventDao;
import avicit.form.datagovernance.entity.AssetLifecycleEvent;
import com.baomidou.dynamic.datasource.annotation.DS;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 资产生命周期服务
 *
 * <p>提供生命周期事件的分页查询、单资产时间线与事件记录（冻结/退役/恢复等操作留痕）。</p>
 *
 * <p>说明：事件表 {@code DG_ASSET_LIFECYCLE_EVENT} 此前只有 DAO/Mapper，没有对外接口，
 * 导致「资产生命周期」页面只能用演示数据。本服务补齐查询与写入通道。</p>
 *
 * @author datagovernance Team
 * @since 2026-11-07
 */
@Service
@DS("lcqd")
public class AssetLifecycleService {

    private static final Logger log = LoggerFactory.getLogger(AssetLifecycleService.class);

    @Autowired
    private AssetLifecycleEventDao assetLifecycleEventDao;

    /**
     * 生命周期事件分页查询
     *
     * @param businessObjectId 业务对象ID（可选）
     * @param eventType        事件类型（可选）
     * @param dataLayer        数据分层（可选）
     * @param pageNum          当前页码
     * @param pageSize         每页条数
     * @return 分页结果
     */
    public PageResult<AssetLifecycleEvent> page(Long businessObjectId, String eventType,
                                                String dataLayer, Integer pageNum, Integer pageSize) {
        int pn = pageNum == null || pageNum < 1 ? 1 : pageNum;
        int ps = pageSize == null || pageSize < 1 ? 20 : pageSize;

        Map<String, Object> condition = new HashMap<>();
        if (businessObjectId != null) {
            condition.put("businessObjectId", businessObjectId);
        }
        if (eventType != null && !eventType.trim().isEmpty()) {
            condition.put("eventType", eventType.trim());
        }
        if (dataLayer != null && !dataLayer.trim().isEmpty()) {
            condition.put("dataLayer", dataLayer.trim());
        }

        int total = assetLifecycleEventDao.selectCount(condition);
        List<AssetLifecycleEvent> list = assetLifecycleEventDao.selectPage((pn - 1) * ps, ps, condition);
        return new PageResult<>(list != null ? list : new ArrayList<>(), total, pn, ps);
    }

    /**
     * 单资产生命周期时间线（按事件时间正序）
     *
     * @param businessObjectId 业务对象ID
     * @return 事件列表
     */
    public List<AssetLifecycleEvent> timeline(Long businessObjectId) {
        if (businessObjectId == null) {
            return new ArrayList<>();
        }
        List<AssetLifecycleEvent> list = assetLifecycleEventDao.findByBusinessObjectId(businessObjectId);
        return list != null ? list : new ArrayList<>();
    }

    /**
     * 记录一条生命周期事件（冻结/退役/恢复/变更等操作留痕）
     *
     * @param body 事件参数：businessObjectId(必填)、eventType(必填)、eventDesc、
     *             operatorUserId、operatorUserName、fromStage、toStage、dataLayer、archivePolicy
     */
    @Transactional(rollbackFor = Exception.class)
    public void record(Map<String, Object> body) {
        if (body == null) {
            throw new IllegalArgumentException("事件参数不能为空");
        }
        Long businessObjectId = toLong(body.get("businessObjectId"));
        if (businessObjectId == null) {
            throw new IllegalArgumentException("businessObjectId 不能为空或非法");
        }
        Object eventTypeObj = body.get("eventType");
        if (eventTypeObj == null || String.valueOf(eventTypeObj).trim().isEmpty()) {
            throw new IllegalArgumentException("eventType 不能为空");
        }

        String operator = body.get("operatorUserName") == null ? null : String.valueOf(body.get("operatorUserName"));
        Map<String, Object> params = new HashMap<>();
        params.put("businessObjectId", businessObjectId);
        params.put("eventType", String.valueOf(eventTypeObj).trim());
        params.put("eventDesc", body.get("eventDesc"));
        params.put("operatorUserId", toLong(body.get("operatorUserId")));
        params.put("operatorUserName", operator);
        params.put("fromStage", body.get("fromStage"));
        params.put("toStage", body.get("toStage"));
        params.put("dataLayer", body.get("dataLayer"));
        params.put("archivePolicy", body.get("archivePolicy"));
        params.put("createBy", operator != null && !operator.isEmpty() ? operator : "SYSTEM");

        assetLifecycleEventDao.insert(params);
        log.info("记录资产生命周期事件, businessObjectId={}, eventType={}, from={}, to={}",
                businessObjectId, params.get("eventType"), params.get("fromStage"), params.get("toStage"));
    }

    /**
     * 安全转 Long（非法值返回 null，避免抛 NumberFormatException 打断接口）
     */
    private Long toLong(Object o) {
        if (o == null) return null;
        if (o instanceof Number) return ((Number) o).longValue();
        try {
            return Long.parseLong(String.valueOf(o).trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
