package avicit.form.datagovernance.entity;

import avicit.form.datagovernance.entity.BaseEntity;

/**
 * 数据源配置实体
 *
 * @author datagovernance Team
 */
public class DataSourceConfig extends BaseEntity {

    private static final long serialVersionUID = 1L;

    /** 数据源名称 */
    private String sourceName;
    /** 数据源类型 */
    private String sourceType;
    /** 主机地址 */
    private String host;
    /** 端口 */
    private Integer port;
    /** 数据库名 */
    private String dbName;
    /** 用户名 */
    private String username;
    /** 加密密码 */
    private String passwordEncrypted;
    /** 连接参数 */
    private String params;
    /** 连接测试 */
    private String connectionTest;
    /** 最大连接池数 */
    private Integer maxPoolSize;
    /** 状态 */
    private String status;
    /** 最后测试时间 */
    private String lastTestTime;
    /** 最后测试结果 */
    private String lastTestResult;
    /** 描述 */
    private String description;

    public String getSourceName() { return sourceName; }
    public void setSourceName(String sourceName) { this.sourceName = sourceName; }

    public String getSourceType() { return sourceType; }
    public void setSourceType(String sourceType) { this.sourceType = sourceType; }

    public String getHost() { return host; }
    public void setHost(String host) { this.host = host; }

    public Integer getPort() { return port; }
    public void setPort(Integer port) { this.port = port; }

    public String getDbName() { return dbName; }
    public void setDbName(String dbName) { this.dbName = dbName; }

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }

    public String getPasswordEncrypted() { return passwordEncrypted; }
    public void setPasswordEncrypted(String passwordEncrypted) { this.passwordEncrypted = passwordEncrypted; }

    public String getParams() { return params; }
    public void setParams(String params) { this.params = params; }

    public String getConnectionTest() { return connectionTest; }
    public void setConnectionTest(String connectionTest) { this.connectionTest = connectionTest; }

    public Integer getMaxPoolSize() { return maxPoolSize; }
    public void setMaxPoolSize(Integer maxPoolSize) { this.maxPoolSize = maxPoolSize; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getLastTestTime() { return lastTestTime; }
    public void setLastTestTime(String lastTestTime) { this.lastTestTime = lastTestTime; }

    public String getLastTestResult() { return lastTestResult; }
    public void setLastTestResult(String lastTestResult) { this.lastTestResult = lastTestResult; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
}
