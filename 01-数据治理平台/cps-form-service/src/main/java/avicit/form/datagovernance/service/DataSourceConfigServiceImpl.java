package avicit.form.datagovernance.service;

import com.baomidou.dynamic.datasource.annotation.DS;
import avicit.form.datagovernance.common.base.BaseServiceImpl;
import avicit.form.datagovernance.dao.DataSourceConfigMapper;
import avicit.form.datagovernance.entity.DataSourceConfig;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service

@DS("lcqd")
public class DataSourceConfigServiceImpl extends BaseServiceImpl<DataSourceConfigMapper, DataSourceConfig> implements IDataSourceConfigService {

    private static final DateTimeFormatter DT_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    @Override
    public Map<String, Object> testConnection(Long id) {
        Map<String, Object> result = new HashMap<>();
        DataSourceConfig ds = baseMapper.selectById(id);
        if (ds == null) {
            result.put("success", false);
            result.put("message", "数据源不存在");
            return result;
        }

        String now = LocalDateTime.now().format(DT_FMT);
        boolean ok = validate(ds);
        ds.setConnectionTest(ok ? "SUCCESS" : "FAILED");
        ds.setLastTestTime(now);
        ds.setLastTestResult(ok ? "SUCCESS" : "FAILED");
        baseMapper.updateById(ds);

        result.put("success", ok);
        result.put("message", ok ? "连接配置校验通过" : "连接配置校验未通过：请检查必填项");
        result.put("testedAt", now);
        result.put("lastTestResult", ok ? "SUCCESS" : "FAILED");
        return result;
    }

    @Override
    public List<Map<String, Object>> getDataSourceTypes() {
        List<Map<String, Object>> types = new ArrayList<>();
        types.add(type("ORACLE", "Oracle"));
        types.add(type("MYSQL", "MySQL"));
        types.add(type("API", "API"));
        types.add(type("CSV", "CSV文件"));
        return types;
    }

    private boolean validate(DataSourceConfig ds) {
        if (isBlank(ds.getSourceName()) || isBlank(ds.getSourceType())) {
            return false;
        }
        String type = ds.getSourceType();
        if ("API".equals(type) || "CSV".equals(type)) {
            return !isBlank(ds.getHost());
        }
        return !isBlank(ds.getHost())
                && ds.getPort() != null && ds.getPort() > 0 && ds.getPort() <= 65535
                && !isBlank(ds.getUsername());
    }

    private boolean isBlank(String s) {
        return s == null || s.trim().isEmpty();
    }

    private Map<String, Object> type(String value, String label) {
        Map<String, Object> m = new HashMap<>();
        m.put("value", value);
        m.put("label", label);
        return m;
    }
}
