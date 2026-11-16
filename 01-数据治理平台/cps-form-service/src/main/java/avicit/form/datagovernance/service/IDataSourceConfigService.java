package avicit.form.datagovernance.service;

import avicit.form.datagovernance.common.base.IService;
import avicit.form.datagovernance.entity.DataSourceConfig;

import java.util.List;
import java.util.Map;

public interface IDataSourceConfigService extends IService<DataSourceConfig> {

    /**
     * 数据源连接测试（基础配置校验 + 状态回写）
     *
     * @param id 数据源主键
     * @return 校验结果，含 success / message / testedAt / lastTestResult
     */
    Map<String, Object> testConnection(Long id);

    /**
     * 数据源类型字典
     *
     * @return 类型列表，每项含 value / label
     */
    List<Map<String, Object>> getDataSourceTypes();
}
