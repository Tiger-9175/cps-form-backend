package avicit.form.dataproduct.settlement.application;

import avicit.form.dataproduct.common.api.DpPageParam;
import avicit.form.dataproduct.common.api.DpPageResult;
import avicit.form.dataproduct.common.context.DpRequestContext;
import avicit.form.dataproduct.common.exception.DpBizException;
import avicit.form.dataproduct.common.util.DpCodeUtil;
import avicit.form.dataproduct.settlement.dao.DpSettlementDao;
import avicit.form.dataproduct.settlement.domain.DpPointAccount;
import avicit.form.dataproduct.settlement.domain.DpPointLog;
import avicit.form.dataproduct.settlement.domain.DpSettlement;
import com.baomidou.dynamic.datasource.annotation.DS;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Map;

/**
 * 积分与结算应用服务：验收即记积分，按人按批次生成结算单。
 */
@DS("lcqd")
@Service("dpSettlementService")
public class DpSettlementService {

    @Autowired
    private DpSettlementDao settlementDao;

    /**
     * 验收通过记积分（账户不存在时自动开户）。
     */
    @Transactional(rollbackFor = Exception.class)
    public void creditPoints(String userId, BigDecimal amount, String bizType,
                             String bizId, String remark) {
        if (userId == null || amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            return;
        }
        if (settlementDao.selectAccount(userId) == null) {
            settlementDao.insertAccount(userId);
        }
        settlementDao.addPoints(userId, amount);
        DpPointAccount account = settlementDao.selectAccount(userId);
        settlementDao.insertPointLog(userId, "EARN", amount,
                account == null ? amount : account.getBalance(), bizType, bizId, remark);
    }

    public DpPointAccount myAccount() {
        String userId = DpRequestContext.currentUserId();
        DpPointAccount account = settlementDao.selectAccount(userId);
        if (account == null) {
            account = new DpPointAccount();
            account.setUserId(userId);
            account.setBalance(BigDecimal.ZERO);
            account.setTotalEarned(BigDecimal.ZERO);
            account.setTotalPaid(BigDecimal.ZERO);
            account.setFrozen(BigDecimal.ZERO);
        }
        return account;
    }

    public DpPageResult<DpPointLog> myLogs(Integer pageNum, Integer pageSize) {
        String userId = DpRequestContext.currentUserId();
        int num = DpPageParam.pageNum(pageNum);
        int size = DpPageParam.pageSize(pageSize);
        List<DpPointLog> items = settlementDao.selectPointLogs(userId,
                DpPageParam.offset(num, size), size);
        long total = settlementDao.countPointLogs(userId);
        return DpPageResult.of(items, total, num, size);
    }

    public DpPageResult<DpSettlement> page(String userId, String status,
                                           Integer pageNum, Integer pageSize) {
        int num = DpPageParam.pageNum(pageNum);
        int size = DpPageParam.pageSize(pageSize);
        String filterUser = DpRequestContext.isAdmin() ? userId : DpRequestContext.currentUserId();
        List<DpSettlement> items = settlementDao.selectSettlementPage(filterUser, status,
                DpPageParam.offset(num, size), size);
        long total = settlementDao.countSettlement(filterUser, status);
        return DpPageResult.of(items, total, num, size);
    }

    /**
     * 生成结算批次：把所有已验收且未结算的工作项按人汇总。
     */
    @Transactional(rollbackFor = Exception.class)
    public int create(String periodStart, String periodEnd) {
        DpRequestContext.requireAdmin();
        Date start = parseDate(periodStart);
        Date end = parseDate(periodEnd);
        List<Map<String, Object>> users = settlementDao.selectUnsettledUsers(periodStart, periodEnd);
        if (users == null || users.isEmpty()) {
            throw new DpBizException("DP-400-110", "没有待结算的已验收工作项");
        }
        int created = 0;
        for (Map<String, Object> user : users) {
            String userId = String.valueOf(user.get("userId"));
            List<Map<String, Object>> items = settlementDao.selectUnsettledItems(userId,
                    periodStart, periodEnd);
            if (items.isEmpty()) {
                continue;
            }
            DpSettlement settlement = new DpSettlement();
            String code = DpCodeUtil.next("ST");
            if (settlementDao.countSettleCode(code) > 0) {
                code = code + "-" + created;
            }
            settlement.setSettleCode(code);
            settlement.setUserId(userId);
            settlement.setPeriodStart(start);
            settlement.setPeriodEnd(end);
            settlement.setItemCount(((Number) user.get("itemCount")).longValue());
            settlement.setAmount(toDecimal(user.get("amount")));
            settlement.setPointAmount(toDecimal(user.get("pointAmount")));
            settlement.setStatus("PENDING");
            settlement.setCreateBy(DpRequestContext.currentUserId());
            settlementDao.insertSettlement(settlement);
            for (Map<String, Object> item : items) {
                settlementDao.insertSettlementItem(settlement.getId(),
                        ((Number) item.get("taskId")).longValue(),
                        ((Number) item.get("workItemId")).longValue(),
                        toDecimal(item.get("amount")),
                        toDecimal(item.get("pointAmount")));
            }
            created++;
        }
        if (created == 0) {
            throw new DpBizException("DP-400-111", "没有可结算的工作项");
        }
        return created;
    }

    @Transactional(rollbackFor = Exception.class)
    public DpSettlement pay(Long id) {
        DpRequestContext.requireAdmin();
        DpSettlement settlement = settlementDao.selectSettlementById(id);
        if (settlement == null) {
            throw new DpBizException("DP-404-070", "结算单不存在");
        }
        if (!"PENDING".equals(settlement.getStatus())) {
            throw new DpBizException("DP-409-100", "只有待结算单可以标记发放");
        }
        settlementDao.paySettlement(id);
        return settlementDao.selectSettlementById(id);
    }

    public List<Map<String, Object>> items(Long settlementId) {
        DpSettlement settlement = settlementDao.selectSettlementById(settlementId);
        if (settlement == null) {
            throw new DpBizException("DP-404-070", "结算单不存在");
        }
        return settlementDao.selectSettlementItems(settlementId);
    }

    private BigDecimal toDecimal(Object value) {
        if (value == null) {
            return BigDecimal.ZERO;
        }
        if (value instanceof BigDecimal) {
            return (BigDecimal) value;
        }
        return new BigDecimal(String.valueOf(value));
    }

    private Date parseDate(String value) {
        if (value == null || value.trim().isEmpty()) {
            return null;
        }
        try {
            return new SimpleDateFormat("yyyy-MM-dd").parse(value.trim());
        } catch (ParseException e) {
            throw new DpBizException("DP-400-112", "日期格式应为 yyyy-MM-dd");
        }
    }
}
