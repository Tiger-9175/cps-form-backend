package avicit.form.datagovernance.dao;


import avicit.form.datagovernance.common.base.BaseMapper;
import avicit.form.datagovernance.entity.DataSubscription;
import org.apache.ibatis.annotations.Mapper;

/**
 * 数据订阅 Mapper 接口
 *
 * <p>继承 {@link BaseMapper}，自动获得通用 CRUD 方法，无需自定义方法。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-28
 */
@Mapper
public interface DataSubscriptionMapper extends BaseMapper<DataSubscription> {
}