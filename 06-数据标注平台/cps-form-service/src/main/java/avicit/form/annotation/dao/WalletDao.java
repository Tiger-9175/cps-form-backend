package avicit.form.annotation.dao;

import avicit.form.annotation.entity.AnMember;
import avicit.form.annotation.entity.AnPointAccount;
import avicit.form.annotation.entity.AnPointLog;
import org.apache.ibatis.annotations.Param;

import java.math.BigDecimal;
import java.util.List;

/** 积分账户与流水 DAO（XML: dao/WalletMapper.xml）。 */
public interface WalletDao {

    AnPointAccount selectAccount(@Param("userId") String userId);

    /** 行锁读，用于结算扣减 */
    AnPointAccount selectAccountForUpdate(@Param("userId") String userId);

    int insertAccount(AnPointAccount account);

    int addBalance(@Param("userId") String userId,
                   @Param("amount") BigDecimal amount,
                   @Param("earned") BigDecimal earned);

    int subtractBalance(@Param("userId") String userId,
                        @Param("amount") BigDecimal amount);

    int insertLog(AnPointLog log);

    List<AnPointLog> selectLogsPage(@Param("userId") String userId,
                                    @Param("changeType") String changeType,
                                    @Param("offset") int offset,
                                    @Param("pageSize") int pageSize);

    long countLogs(@Param("userId") String userId, @Param("changeType") String changeType);

    BigDecimal sumEarnedSince(@Param("userId") String userId, @Param("days") int days);

    AnMember selectMember(@Param("userId") String userId);

    int insertMember(AnMember member);

    int updateMemberStats(@Param("userId") String userId);
}
