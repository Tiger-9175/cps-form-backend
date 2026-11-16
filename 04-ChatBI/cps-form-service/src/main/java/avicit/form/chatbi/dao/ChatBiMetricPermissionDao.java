package avicit.form.chatbi.dao;

import com.baomidou.dynamic.datasource.annotation.DS;

import java.util.List;
import java.util.Map;

/** 指标级权限读取。 */
@DS("lcqd")
public interface ChatBiMetricPermissionDao {

    List<Map<String, Object>> findAll();
}
