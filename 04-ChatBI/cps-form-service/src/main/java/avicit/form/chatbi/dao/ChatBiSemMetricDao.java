package avicit.form.chatbi.dao;

import avicit.form.chatbi.entity.ChatBiSemMetric;
import com.baomidou.dynamic.datasource.annotation.DS;

import java.util.List;

/** 指标字典 DAO（XML 与接口同包同名）。 */
@DS("lcqd")
public interface ChatBiSemMetricDao {

    List<ChatBiSemMetric> findAll();

    ChatBiSemMetric findByCode(String metricCode);

    ChatBiSemMetric findByName(String metricName);

    int insert(ChatBiSemMetric metric);

    int update(ChatBiSemMetric metric);

    int deleteByName(String metricName);

    int count();
}
