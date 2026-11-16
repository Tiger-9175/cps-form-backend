package avicit.form.datagovernance.service;

import avicit.form.datagovernance.dao.NotificationMessageDao;
import avicit.form.datagovernance.entity.NotificationMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import com.baomidou.dynamic.datasource.annotation.DS;

/**
 * 通知消息管理服务
 *
 * @author datagovernance Team
 * @since 2026-07-21
 */
@Service
@DS("lcqd")
public class NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);

    @Autowired
    private NotificationMessageDao notificationMessageDao;

    /**
     * 分页获取通知列表（默认按全部接收人）
     */
    public List<NotificationMessage> getNotificationList(int pageNum, int pageSize) {
        int offset = (pageNum - 1) * pageSize;
        return notificationMessageDao.findByRecipient(null, offset, pageSize);
    }

    /**
     * 获取通知总数
     */
    public int countNotifications() {
        return notificationMessageDao.countByRecipient(null);
    }

    /**
     * 标记通知为已读
     */
    public void markAsRead(Long id) {
        log.info("标记通知已读, id={}", id);
        notificationMessageDao.markAsRead(id);
    }

    /**
     * 标记所有通知为已读
     */
    public void markAllAsRead() {
        log.info("标记所有通知已读");
        notificationMessageDao.markAllAsRead(null);
    }

    /**
     * 获取未读通知数量
     */
    public int getUnreadCount(String userId) {
        Long count = notificationMessageDao.countUnread(userId);
        return count != null ? count.intValue() : 0;
    }
}
