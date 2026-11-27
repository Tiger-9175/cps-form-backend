package avicit.form.annotation.service;

import com.baomidou.dynamic.datasource.annotation.DS;

import avicit.form.annotation.common.BizException;
import avicit.form.annotation.common.CodeUtil;
import avicit.form.annotation.common.PageParam;
import avicit.form.annotation.common.PageResult;
import avicit.form.annotation.common.RequestContext;
import avicit.form.annotation.dao.SettlementDao;
import avicit.form.annotation.dao.TaskDao;
import avicit.form.annotation.dto.SettlementRequest;
import avicit.form.annotation.entity.AnSettlement;
import avicit.form.annotation.entity.AnSettlementItem;
import avicit.form.annotation.entity.AnTaskItem;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 结算服务：把「已验收且未结算」的任务包按人汇总成结算单，发放时扣减积分。
 */
@DS("lcqd")
@Service("ansettlementService")
public class SettlementService {

    @Autowired
    private SettlementDao settlementDao;

    @Autowired
    private TaskDao taskDao;

    @Autowired
    private WalletService walletService;

    @Autowired
    private LogService logService;

    public PageResult<AnSettlement> page(String status, String userId, Integer pageNum, Integer pageSize) {
        int num = PageParam.pageNum(pageNum);
        int size = PageParam.pageSize(pageSize);
        List<AnSettlement> rows = settlementDao.selectPage(status, userId,
                PageParam.offset(num, size), size);
        return new PageResult<AnSettlement>(rows, settlementDao.countPage(status, userId), num, size);
    }

    public Map<String, Object> detail(Long id) {
        AnSettlement settlement = settlementDao.selectById(id);
        if (settlement == null) {
            throw new BizException("结算单不存在");
        }
        Map<String, Object> result = new LinkedHashMap<String, Object>();
        result.put("settlement", settlement);
        result.put("items", settlementDao.selectItems(id));
        return result;
    }

    /**
     * 生成结算单：同一批任务包只会被结算一次（SETTLEMENT_ITEM.TASK_ITEM_ID 唯一）。
     */
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> generate(SettlementRequest request) {
        RequestContext.requireAdmin();
        Date start = request == null ? null : request.getPeriodStart();
        Date end = request == null ? null : request.getPeriodEnd();
        if (start == null) {
            start = new Date(System.currentTimeMillis() - 30L * 24 * 3600 * 1000);
        }
        if (end == null) {
            end = new Date();
        }
        if (start.after(end)) {
            throw new BizException("结算周期的开始日期不能晚于结束日期");
        }

        String userId = request == null ? null : request.getUserId();
        List<AnTaskItem> settleable = taskDao.selectSettleable(userId, start, end);
        if (settleable.isEmpty()) {
            throw new BizException("该周期内没有「已验收且未结算」的任务包");
        }

        Map<String, List<AnTaskItem>> grouped = new LinkedHashMap<String, List<AnTaskItem>>();
        for (AnTaskItem item : settleable) {
            String key = item.getAssigneeId();
            if (key == null) {
                continue;
            }
            List<AnTaskItem> bucket = grouped.get(key);
            if (bucket == null) {
                bucket = new ArrayList<AnTaskItem>();
                grouped.put(key, bucket);
            }
            bucket.add(item);
        }

        int created = 0;
        BigDecimal totalAmount = BigDecimal.ZERO;
        BigDecimal totalPoints = BigDecimal.ZERO;
        for (Map.Entry<String, List<AnTaskItem>> entry : grouped.entrySet()) {
            String assigneeId = entry.getKey();
            List<AnTaskItem> items = entry.getValue();

            BigDecimal amount = BigDecimal.ZERO;
            BigDecimal points = BigDecimal.ZERO;
            String userName = null;
            for (AnTaskItem item : items) {
                amount = amount.add(item.getPriceAmount() == null ? BigDecimal.ZERO : item.getPriceAmount());
                points = points.add(item.getPointAmount() == null ? BigDecimal.ZERO : item.getPointAmount());
                userName = item.getAssigneeName() == null ? userName : item.getAssigneeName();
            }

            AnSettlement settlement = new AnSettlement();
            settlement.setSettleCode(CodeUtil.next("ST"));
            settlement.setUserId(assigneeId);
            settlement.setUserName(userName);
            settlement.setPeriodStart(start);
            settlement.setPeriodEnd(end);
            settlement.setItemCount(items.size());
            settlement.setAmount(amount);
            settlement.setPointAmount(points);
            settlement.setStatus("PENDING");
            settlement.setCreateBy(RequestContext.currentOperator());
            settlementDao.insert(settlement);

            for (AnTaskItem item : items) {
                int marked = taskDao.markSettled(item.getId(), settlement.getId());
                if (marked == 0) {
                    continue;
                }
                AnSettlementItem detail = new AnSettlementItem();
                detail.setSettlementId(settlement.getId());
                detail.setTaskId(item.getTaskId());
                detail.setTaskItemId(item.getId());
                detail.setTaskName(item.getTaskName());
                detail.setAmount(item.getPriceAmount());
                detail.setPointAmount(item.getPointAmount());
                settlementDao.insertItem(detail);
            }
            created++;
            totalAmount = totalAmount.add(amount);
            totalPoints = totalPoints.add(points);
        }

        logService.record("SETTLEMENT", "GENERATE", "SETTLEMENT", null,
                "生成 " + created + " 张结算单，金额 " + totalAmount + "，积分 " + totalPoints);

        Map<String, Object> result = new LinkedHashMap<String, Object>();
        result.put("count", created);
        result.put("amount", totalAmount);
        result.put("points", totalPoints);
        result.put("itemCount", settleable.size());
        return result;
    }

    @Transactional(rollbackFor = Exception.class)
    public void pay(Long id) {
        RequestContext.requireAdmin();
        AnSettlement settlement = settlementDao.selectById(id);
        if (settlement == null) {
            throw new BizException("结算单不存在");
        }
        if (!"PENDING".equals(settlement.getStatus())) {
            throw new BizException("只有待发放的结算单可以发放");
        }
        walletService.settle(settlement.getUserId(), settlement.getPointAmount(), id);
        settlementDao.updateStatus(id, "PAID", new Date(), RequestContext.currentOperator());
        logService.record("SETTLEMENT", "PAY", "SETTLEMENT", id,
                "发放 " + settlement.getPointAmount() + " 积分给 " + settlement.getUserName());
    }
}
