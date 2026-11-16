package avicit.form.chatbi.dao;

import avicit.form.chatbi.entity.ChatBiSubscription;
import com.baomidou.dynamic.datasource.annotation.DS;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 问数订阅。 */
@DS("lcqd")
public interface ChatBiSubscriptionDao {

    List<ChatBiSubscription> findByUser(@Param("userId") String userId);

    List<ChatBiSubscription> findDue(@Param("limit") int limit);

    ChatBiSubscription findById(@Param("id") Long id, @Param("userId") String userId);

    int insert(ChatBiSubscription item);

    int update(@Param("id") Long id,
               @Param("userId") String userId,
               @Param("name") String name,
               @Param("question") String question,
               @Param("frequency") String frequency);

    int setEnabled(@Param("id") Long id,
                   @Param("userId") String userId,
                   @Param("enabled") String enabled);

    int delete(@Param("id") Long id, @Param("userId") String userId);

    int markRun(@Param("id") Long id,
                @Param("status") String status,
                @Param("message") String message,
                @Param("frequency") String frequency);
}
