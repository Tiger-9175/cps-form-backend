package avicit.form.annotation.service;

import com.baomidou.dynamic.datasource.annotation.DS;

import avicit.form.annotation.common.BizException;
import avicit.form.annotation.common.PageParam;
import avicit.form.annotation.common.PageResult;
import avicit.form.annotation.common.RequestContext;
import avicit.form.annotation.dao.SettlementDao;
import avicit.form.annotation.dao.WalletDao;
import avicit.form.annotation.entity.AnMember;
import avicit.form.annotation.entity.AnPointAccount;
import avicit.form.annotation.entity.AnPointLog;
import avicit.form.annotation.entity.AnSettlement;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 积分服务：账户余额 + 流水 + 标注员档案。
 *
 * <p>积分在「验收」时确认（{@link #earn}），在「结算发放」时扣减（{@link #settle}），
 * 中间状态不会产生可提现余额，避免抢量刷单。</p>
 */
@DS("lcqd")
@Service("anwalletService")
public class WalletService {

    @Autowired
    private WalletDao walletDao;

    @Autowired
    private SettlementDao settlementDao;

    public Map<String, Object> account() {
        String userId = RequestContext.currentOperator();
        String userName = RequestContext.currentOperatorName();
        AnPointAccount account = ensureAccount(userId, userName);

        Map<String, Object> result = new LinkedHashMap<String, Object>();
        result.put("userId", account.getUserId());
        result.put("userName", account.getUserName());
        result.put("balance", account.getBalance());
        result.put("totalEarned", account.getTotalEarned());
        result.put("totalPaid", account.getTotalPaid());
        result.put("todayEarned", walletDao.sumEarnedSince(userId, 1));
        result.put("monthEarned", walletDao.sumEarnedSince(userId, 30));
        result.put("member", walletDao.selectMember(userId));
        return result;
    }

    public PageResult<AnPointLog> logs(String changeType, Integer pageNum, Integer pageSize) {
        String userId = RequestContext.currentOperator();
        int num = PageParam.pageNum(pageNum);
        int size = PageParam.pageSize(pageSize);
        List<AnPointLog> rows = walletDao.selectLogsPage(userId, changeType,
                PageParam.offset(num, size), size);
        return new PageResult<AnPointLog>(rows, walletDao.countLogs(userId, changeType), num, size);
    }

    public PageResult<AnSettlement> settlements(String status, Integer pageNum, Integer pageSize) {
        String userId = RequestContext.currentOperator();
        int num = PageParam.pageNum(pageNum);
        int size = PageParam.pageSize(pageSize);
        List<AnSettlement> rows = settlementDao.selectPage(status, userId,
                PageParam.offset(num, size), size);
        return new PageResult<AnSettlement>(rows, settlementDao.countPage(status, userId), num, size);
    }

    /**
     * 验收记积分：余额与累计获得同步增加，并写一条 EARN 流水。
     */
    @Transactional(rollbackFor = Exception.class)
    public void earn(String userId, String userName, BigDecimal points, Long bizId, String remark) {
        if (userId == null || points == null || points.compareTo(BigDecimal.ZERO) <= 0) {
            return;
        }
        ensureAccount(userId, userName);
        AnPointAccount account = walletDao.selectAccountForUpdate(userId);
        BigDecimal after = account.getBalance().add(points);

        AnPointLog pointLog = new AnPointLog();
        pointLog.setUserId(userId);
        pointLog.setUserName(userName == null ? account.getUserName() : userName);
        pointLog.setChangeType("EARN");
        pointLog.setAmount(points);
        pointLog.setBalanceAfter(after);
        pointLog.setBizType("TASK");
        pointLog.setBizId(bizId);
        pointLog.setRemark(remark);
        walletDao.insertLog(pointLog);

        walletDao.addBalance(userId, points, points);
        walletDao.updateMemberStats(userId);
    }

    /**
     * 结算发放：余额扣减，写一条 SETTLE 流水（金额为负）。
     */
    @Transactional(rollbackFor = Exception.class)
    public void settle(String userId, BigDecimal amount, Long settlementId) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            return;
        }
        AnPointAccount account = walletDao.selectAccountForUpdate(userId);
        if (account == null) {
            throw new BizException("结算对象没有积分账户：" + userId);
        }
        if (account.getBalance().compareTo(amount) < 0) {
            throw new BizException("积分余额不足（可用 " + account.getBalance() + "，需发放 " + amount + "）");
        }
        BigDecimal after = account.getBalance().subtract(amount);

        AnPointLog pointLog = new AnPointLog();
        pointLog.setUserId(userId);
        pointLog.setUserName(account.getUserName());
        pointLog.setChangeType("SETTLE");
        pointLog.setAmount(amount.negate());
        pointLog.setBalanceAfter(after);
        pointLog.setBizType("SETTLEMENT");
        pointLog.setBizId(settlementId);
        pointLog.setRemark("结算发放");
        walletDao.insertLog(pointLog);

        walletDao.subtractBalance(userId, amount);
    }

    @Transactional(rollbackFor = Exception.class)
    public AnPointAccount ensureAccount(String userId, String userName) {
        AnPointAccount account = walletDao.selectAccount(userId);
        if (account != null) {
            return account;
        }
        AnPointAccount fresh = new AnPointAccount();
        fresh.setUserId(userId);
        fresh.setUserName(userName);
        try {
            walletDao.insertAccount(fresh);
        } catch (DuplicateKeyException ignore) {
            // 并发下另一个请求已创建，直接复用
        }
        account = walletDao.selectAccount(userId);
        if (account == null) {
            throw new BizException("积分账户初始化失败");
        }
        return account;
    }

    @Transactional(rollbackFor = Exception.class)
    public void ensureMember(String userId, String userName) {
        if (walletDao.selectMember(userId) != null) {
            return;
        }
        AnMember member = new AnMember();
        member.setUserId(userId);
        member.setUserName(userName);
        member.setLevelNo("BRONZE");
        member.setStatus("ACTIVE");
        try {
            walletDao.insertMember(member);
        } catch (DuplicateKeyException ignore) {
            // 并发下已存在
        }
    }
}
