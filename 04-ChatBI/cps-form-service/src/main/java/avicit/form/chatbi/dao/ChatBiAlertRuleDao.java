package avicit.form.chatbi.dao;

import avicit.form.chatbi.entity.ChatBiAlertRule;
import com.baomidou.dynamic.datasource.annotation.DS;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 阈值告警规则 DAO。 */
@DS("lcqd")
public interface ChatBiAlertRuleDao {

    List<ChatBiAlertRule> findByUser(@Param("userId") String userId);

    List<ChatBiAlertRule> findEnabled(@Param("userId") String userId,
                                      @Param("metricCode") String metricCode);

    ChatBiAlertRule findById(@Param("id") Long id);

    int insert(ChatBiAlertRule rule);

    int update(ChatBiAlertRule rule);

    int delete(@Param("id") Long id, @Param("userId") String userId);

    int touchTrigger(@Param("id") Long id);
}
