package avicit.form.chatbi.dao;

import avicit.form.chatbi.entity.ChatBiMetricVersion;
import com.baomidou.dynamic.datasource.annotation.DS;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 指标版本/审批 DAO。 */
@DS("lcqd")
public interface ChatBiMetricVersionDao {

    List<ChatBiMetricVersion> findByMetricName(@Param("metricName") String metricName);

    ChatBiMetricVersion findById(@Param("id") Long id);

    List<ChatBiMetricVersion> findPending();

    int insert(ChatBiMetricVersion version);

    int nextVersionNo(@Param("metricName") String metricName);

    int updatePending(ChatBiMetricVersion version);

    int updateStatus(@Param("id") Long id,
                     @Param("status") String status,
                     @Param("approverId") String approverId,
                     @Param("approverName") String approverName,
                     @Param("commentText") String commentText);
}
