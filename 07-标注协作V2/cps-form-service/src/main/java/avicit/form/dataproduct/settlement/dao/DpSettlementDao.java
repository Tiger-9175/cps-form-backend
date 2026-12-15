package avicit.form.dataproduct.settlement.dao;

import avicit.form.dataproduct.settlement.domain.DpPointAccount;
import avicit.form.dataproduct.settlement.domain.DpPointLog;
import avicit.form.dataproduct.settlement.domain.DpSettlement;
import org.apache.ibatis.annotations.Param;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/** 积分 / 结算 DAO（XML: settlement/dao/DpSettlementMapper.xml）。 */
public interface DpSettlementDao {

    DpPointAccount selectAccount(@Param("userId") String userId);

    int insertAccount(@Param("userId") String userId);

    int addPoints(@Param("userId") String userId, @Param("amount") BigDecimal amount);

    int insertPointLog(@Param("userId") String userId,
                       @Param("changeType") String changeType,
                       @Param("amount") BigDecimal amount,
                       @Param("balanceAfter") BigDecimal balanceAfter,
                       @Param("bizType") String bizType,
                       @Param("bizId") String bizId,
                       @Param("remark") String remark);

    List<DpPointLog> selectPointLogs(@Param("userId") String userId,
                                     @Param("offset") int offset,
                                     @Param("pageSize") int pageSize);

    long countPointLogs(@Param("userId") String userId);

    List<Map<String, Object>> selectUnsettledUsers(@Param("periodStart") String periodStart,
                                                   @Param("periodEnd") String periodEnd);

    List<Map<String, Object>> selectUnsettledItems(@Param("userId") String userId,
                                                   @Param("periodStart") String periodStart,
                                                   @Param("periodEnd") String periodEnd);

    int insertSettlement(DpSettlement settlement);

    DpSettlement selectSettlementById(@Param("id") Long id);

    List<DpSettlement> selectSettlementPage(@Param("userId") String userId,
                                            @Param("status") String status,
                                            @Param("offset") int offset,
                                            @Param("pageSize") int pageSize);

    long countSettlement(@Param("userId") String userId, @Param("status") String status);

    int paySettlement(@Param("id") Long id);

    int countSettleCode(@Param("code") String code);

    int insertSettlementItem(@Param("settlementId") Long settlementId,
                             @Param("taskId") Long taskId,
                             @Param("workItemId") Long workItemId,
                             @Param("amount") BigDecimal amount,
                             @Param("pointAmount") BigDecimal pointAmount);

    List<Map<String, Object>> selectSettlementItems(@Param("settlementId") Long settlementId);
}
