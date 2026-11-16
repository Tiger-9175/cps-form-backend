package avicit.form.datagovernance.service;

import avicit.form.datagovernance.common.EntityConvertUtil;
import avicit.form.datagovernance.dao.DataApiConfigDao;
import avicit.form.datagovernance.entity.DataApiConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import com.baomidou.dynamic.datasource.annotation.DS;

/**
 * API 市场 Service
 * 作为 DataApiConfigDao 的门面层，提供面向消费者的 API 列表、详情、上下架操作。
 * @author datagovernance Team
 */
@Service
@DS("lcqd")
public class ApiMarketService {

    private static final Logger log = LoggerFactory.getLogger(ApiMarketService.class);

    @Autowired
    private DataApiConfigDao dataApiConfigDao;

    /**
     * 获取ApiList。
     *
     * @param pageNum int
     * @param pageSize int
     * @param keyword String
     * @param status String
     *
     * @return List<Map<String, Object>> 结果列表
     */
    public List<Map<String, Object>> getApiList(int pageNum, int pageSize, String keyword, String status) {
        Map<String, Object> params = new HashMap<>();
        params.put("offset", (Math.max(pageNum, 1) - 1) * Math.max(pageSize, 1));
        params.put("limit", Math.max(pageSize, 1));
        if (keyword != null && !keyword.isEmpty()) params.put("keyword", keyword);
        if (status != null && !status.isEmpty()) params.put("status", status);
        return EntityConvertUtil.toMapList(dataApiConfigDao.findPage(params));
    }

    /**
     * 统计Apis数量。
     *
     * @param keyword String
     * @param status String
     *
     * @return int 影响行数或计数
     */
    public int countApis(String keyword, String status) {
        Map<String, Object> params = new HashMap<>();
        if (keyword != null && !keyword.isEmpty()) params.put("keyword", keyword);
        if (status != null && !status.isEmpty()) params.put("status", status);
        return dataApiConfigDao.countPage(params);
    }

    public Map<String, Object> getApiDetail(Long id) {
        DataApiConfig config = dataApiConfigDao.findById(id);
        if (config == null) return Collections.emptyMap();
        return EntityConvertUtil.toMap(config);
    }

    public void publishApi(Long id) {
        dataApiConfigDao.updateStatus(id, "PUBLISHED", null);
        log.info("API 已发布：id={}", id);
    }

    public void offlineApi(Long id) {
        dataApiConfigDao.updateStatus(id, "OFFLINE", null);
        log.info("API 已下架：id={}", id);
    }
}
