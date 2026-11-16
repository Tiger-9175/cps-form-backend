package avicit.form.datagovernance.service;

import avicit.form.datagovernance.dao.WarehouseLayerConfigDao;
import avicit.form.datagovernance.entity.WarehouseLayerConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.regex.Pattern;
import com.baomidou.dynamic.datasource.annotation.DS;

/**
 * 数仓分层规范配置服务
 *
 * <p>提供分层规范的 CRUD 管理和表名规范校验功能。
 * 建模平台发布表时调用 {@link #validateTableName} 校验表名是否符合分层规范。</p>
 */
@Service
@DS("lcqd")
public class WarehouseLayerConfigService {

    private static final Logger log = LoggerFactory.getLogger(WarehouseLayerConfigService.class);

    @Autowired
    private WarehouseLayerConfigDao warehouseLayerConfigDao;

    /**
     * 获取所有分层配置（按层级排序）
     */
    public List<WarehouseLayerConfig> getAllLayers() {
        log.debug("获取所有分层配置");
        return warehouseLayerConfigDao.findAll();
    }

    /**
     * 按分层编码获取配置
     */
    public WarehouseLayerConfig getLayerByCode(String layerCode) {
        log.debug("获取分层配置, layerCode={}", layerCode);
        return warehouseLayerConfigDao.findByCode(layerCode);
    }

    /**
     * 按ID获取配置
     */
    public WarehouseLayerConfig getLayerById(Long id) {
        log.debug("获取分层配置, id={}", id);
        return warehouseLayerConfigDao.findById(id);
    }

    /**
     * 新增分层配置
     */
    public void createLayer(WarehouseLayerConfig config) {
        log.info("新增分层配置, layerCode={}", config.getLayerCode());
        // 检查编码是否已存在
        WarehouseLayerConfig existing = warehouseLayerConfigDao.findByCode(config.getLayerCode());
        if (existing != null) {
            throw new IllegalArgumentException("分层编码已存在：" + config.getLayerCode());
        }
        if (config.getEnabled() == null) {
            config.setEnabled(1);
        }
        warehouseLayerConfigDao.insert(config);
    }

    /**
     * 更新分层配置
     */
    public void updateLayer(WarehouseLayerConfig config) {
        log.info("更新分层配置, id={}", config.getId());
        if (config.getId() == null) {
            throw new IllegalArgumentException("更新分层配置时ID不能为空");
        }
        warehouseLayerConfigDao.update(config);
    }

    /**
     * 删除分层配置
     */
    public void deleteLayer(Long id) {
        log.info("删除分层配置, id={}", id);
        warehouseLayerConfigDao.delete(id);
    }

    // ====== 命名规范校验 ======

    /**
     * 校验表名是否符合指定分层的命名规范
     *
     * @param tableName 表名
     * @param layerCode 分层编码
     * @return 校验结果对象
     */
    public ValidationResult validateTableName(String tableName, String layerCode) {
        log.debug("校验表名规范, tableName={}, layerCode={}", tableName, layerCode);

        ValidationResult result = new ValidationResult();
        result.setTableName(tableName);
        result.setLayerCode(layerCode);

        WarehouseLayerConfig config = warehouseLayerConfigDao.findByCode(layerCode);
        if (config == null) {
            result.setValid(false);
            result.setMessage("分层编码不存在：" + layerCode);
            return result;
        }

        result.setLayerName(config.getLayerName());

        // 校验前缀
        String prefix = config.getTablePrefix();
        if (prefix != null && !prefix.isEmpty() && !tableName.toLowerCase().startsWith(prefix.toLowerCase())) {
            result.setValid(false);
            result.setMessage("表名 [" + tableName + "] 不符合分层 [" + config.getLayerName() + "] 的前缀规范，应以 '" + prefix + "' 开头");
            return result;
        }

        // 校验正则
        String pattern = config.getTableNamePattern();
        if (pattern != null && !pattern.isEmpty()) {
            try {
                if (!Pattern.matches(pattern, tableName.toLowerCase())) {
                    result.setValid(false);
                    result.setMessage("表名 [" + tableName + "] 不符合分层 [" + config.getLayerName() + "] 的命名规范，正则：" + pattern);
                    return result;
                }
            } catch (Exception e) {
                log.warn("分层正则表达式格式错误, pattern={}", pattern);
            }
        }

        result.setValid(true);
        result.setMessage("表名符合 " + config.getLayerName() + " 分层规范");
        return result;
    }

    /**
     * 校验结果对象
     */
    public static class ValidationResult {
        private String tableName;
        private String layerCode;
        private String layerName;
        private boolean isValid;
        private String message;

        public String getTableName() { return tableName; }
        public void setTableName(String tableName) { this.tableName = tableName; }

        public String getLayerCode() { return layerCode; }
        public void setLayerCode(String layerCode) { this.layerCode = layerCode; }

        public String getLayerName() { return layerName; }
        public void setLayerName(String layerName) { this.layerName = layerName; }

        public boolean isValid() { return isValid; }
        public void setValid(boolean valid) { isValid = valid; }

        public String getMessage() { return message; }
        public void setMessage(String message) { this.message = message; }
    }
}
