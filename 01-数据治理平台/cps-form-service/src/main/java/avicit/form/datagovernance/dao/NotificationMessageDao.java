package avicit.form.datagovernance.dao;


import avicit.form.datagovernance.entity.NotificationMessage;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/**
 * 通知消息数据访问接口
 */
@Mapper
public interface NotificationMessageDao {

    /**
     * 分页查询接收人的通知消息
     */
    List<NotificationMessage> findByRecipient(@Param("recipient") String recipient, @Param("offset") int offset, @Param("limit") int limit);

    /**
     * 统计接收人的未读消息数量
     */
    Long countUnread(@Param("recipient") String recipient);

    /**
     * 插入通知消息
     */
    void insert(Map<String, Object> params);

    /**
     * 批量插入通知消息
     */
    void batchInsertMessages(@Param("list") List<Map<String, Object>> messages);

    /**
     * 标记消息为已读
     */
    void markAsRead(@Param("id") Long id);

    /**
     * 标记接收人的所有消息为已读
     */
    void markAllAsRead(@Param("recipient") String recipient);

    /**
     * 删除通知消息
     */
    void delete(@Param("id") Long id);

    /**
     * 根据接收人和已读状态分页查询消息
     */
    List<NotificationMessage> findByRecipientAndRead(@Param("recipient") String recipient, @Param("isRead") Integer isRead, @Param("offset") int offset, @Param("limit") int limit);

    /**
     * 统计接收人的消息总数
     */
    int countByRecipient(@Param("recipient") String recipient);
}
