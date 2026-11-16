package avicit.form.datagovernance.dao;


import avicit.form.datagovernance.entity.DataSubscription;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 数据订阅数据访问接口
 * 用于管理数据治理中的数据订阅功能，用户可订阅表结构变更、质量问题等通知
 */
@Mapper
public interface DataSubscriptionDao {

    List<DataSubscription> findBySubscriber(@Param("subscriber") String subscriber);

    List<DataSubscription> findBySubscriberWithFilter(@Param("subscriber") String subscriber,
                                                       @Param("keyword") String keyword,
                                                       @Param("type") String type,
                                                       @Param("status") String status);

    DataSubscription findByTableAndType(@Param("tableName") String tableName, @Param("subType") String subType, @Param("subscriber") String subscriber);

    void insert(DataSubscription subscription);

    void delete(@Param("id") Long id);

    void updateStatus(@Param("id") Long id, @Param("status") String status);

    List<DataSubscription> findByTableAndSubType(@Param("tableName") String tableName, @Param("subType") String subType);

    DataSubscription findById(@Param("id") Long id);

    List<DataSubscription> findByTableName(@Param("tableName") String tableName);

    List<DataSubscription> findByTableNames(@Param("tableNames") List<String> tableNames);

    int countByUser(@Param("subscriber") String subscriber);

    int countBySubscriberAndTable(@Param("subscriber") String subscriber, @Param("tableName") String tableName);
}
