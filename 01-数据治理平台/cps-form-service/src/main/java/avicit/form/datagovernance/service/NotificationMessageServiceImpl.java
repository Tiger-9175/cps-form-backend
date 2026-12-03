package avicit.form.datagovernance.service;

import com.baomidou.dynamic.datasource.annotation.DS;
import avicit.form.datagovernance.common.base.BaseServiceImpl;
import avicit.form.datagovernance.dao.NotificationMessageMapper;
import avicit.form.datagovernance.entity.NotificationMessage;
import org.springframework.stereotype.Service;

/**
 * 通知消息 Service 实现
 *
 * <p>继承 {@link BaseServiceImpl}，自动获得通用 CRUD 实现。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-28
 */
@Service
@DS("lcqd")
public class NotificationMessageServiceImpl
        extends BaseServiceImpl<NotificationMessageMapper, NotificationMessage>
        implements INotificationMessageService {
}