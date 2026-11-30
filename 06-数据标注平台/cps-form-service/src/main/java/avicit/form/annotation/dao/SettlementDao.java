package avicit.form.annotation.dao;

import avicit.form.annotation.entity.AnSettlement;
import avicit.form.annotation.entity.AnSettlementItem;
import org.apache.ibatis.annotations.Param;

import java.util.Date;
import java.util.List;

/** 结算 DAO（XML: dao/SettlementMapper.xml）。 */
public interface SettlementDao {

    List<AnSettlement> selectPage(@Param("status") String status,
                                  @Param("userId") String userId,
                                  @Param("offset") int offset,
                                  @Param("pageSize") int pageSize);

    long countPage(@Param("status") String status, @Param("userId") String userId);

    AnSettlement selectById(@Param("id") Long id);

    int insert(AnSettlement settlement);

    int insertItem(AnSettlementItem item);

    List<AnSettlementItem> selectItems(@Param("settlementId") Long settlementId);

    int updateStatus(@Param("id") Long id,
                     @Param("status") String status,
                     @Param("payTime") Date payTime,
                     @Param("operator") String operator);
}
