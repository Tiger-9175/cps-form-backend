package avicit.form.chatbi.dao;

import com.baomidou.dynamic.datasource.annotation.DS;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/** 运营告警确认/静默状态。 */
@DS("lcqd")
public interface ChatBiOpsAlertDao {

    List<Map<String, Object>> findAll();

    int ack(@Param("code") String code, @Param("user") String user);

    int silence(@Param("code") String code, @Param("minutes") int minutes,
                @Param("user") String user);
}
