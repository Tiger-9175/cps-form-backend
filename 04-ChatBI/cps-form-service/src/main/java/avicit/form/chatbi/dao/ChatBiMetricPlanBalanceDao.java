package avicit.form.chatbi.dao;

import com.baomidou.dynamic.datasource.annotation.DS;

import java.util.List;
import java.util.Map;

/** 计划均衡宽表 DAO（生产表 CHATBI_METRIC_PLAN_BALANCE）。 */
@DS("lcqd")
public interface ChatBiMetricPlanBalanceDao {

    List<Map<String, Object>> findAll();
}
