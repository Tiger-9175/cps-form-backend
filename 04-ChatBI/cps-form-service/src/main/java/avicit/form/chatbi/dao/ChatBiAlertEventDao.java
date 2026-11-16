package avicit.form.chatbi.dao;

import avicit.form.chatbi.entity.ChatBiAlertEvent;
import com.baomidou.dynamic.datasource.annotation.DS;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 告警事件 DAO。 */
@DS("lcqd")
public interface ChatBiAlertEventDao {

    int insert(ChatBiAlertEvent event);

    List<ChatBiAlertEvent> recent(@Param("userId") String userId, @Param("limit") int limit);
}
