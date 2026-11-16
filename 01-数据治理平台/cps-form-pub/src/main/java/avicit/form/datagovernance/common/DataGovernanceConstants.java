package avicit.form.datagovernance.common;

/**
 * 数据治理系统常量类
 * 定义数据治理模块中使用的各种常量，包括状态、类型、操作等
 */
public class DataGovernanceConstants {

    private DataGovernanceConstants() {
    }

    /** 质量问题状态：打开/待处理 */
    public static final String STATUS_OPEN = "OPEN";
    /** 质量问题状态：已修复 */
    public static final String STATUS_FIXED = "FIXED";
    /** 质量问题状态：已忽略 */
    public static final String STATUS_IGNORED = "IGNORED";
    /** 质量问题状态：全部（用于查询过滤） */
    public static final String STATUS_ALL = "ALL";

    /** 问题类型：缺少外键 */
    public static final String ISSUE_TYPE_MISSING_FOREIGN_KEY = "MISSING_FOREIGN_KEY";
    /** 问题类型：孤立表（无任何关联关系的表） */
    public static final String ISSUE_TYPE_ORPHAN_TABLE = "ORPHAN_TABLE";
    /** 问题类型：命名规范问题 */
    public static final String ISSUE_TYPE_NAMING_CONVENTION = "NAMING_CONVENTION";
    /** 问题类型：数据类型不匹配 */
    public static final String ISSUE_TYPE_TYPE_MISMATCH = "TYPE_MISMATCH";
    /** 问题类型：自定义SQL检测 */
    public static final String ISSUE_TYPE_CUSTOM_SQL = "CUSTOM_SQL";
    /** 问题类型：空值率超标 */
    public static final String ISSUE_TYPE_NULL_RATE = "NULL_RATE";
    /** 问题类型：重复率超标 */
    public static final String ISSUE_TYPE_DUPLICATE_RATE = "DUPLICATE_RATE";
    /** 问题类型：值域异常 */
    public static final String ISSUE_TYPE_VALUE_RANGE = "VALUE_RANGE";
    /** 问题类型：行数超标 */
    public static final String ISSUE_TYPE_ROW_COUNT = "ROW_COUNT";
    /**
     * 问题类型：格式不符（A2）。
     * <p>依据监控条目绑定的数据标准条目（DATA_STANDARD_ITEM.REGEX_PATTERN）校验字段取值格式，
     * 优先级：规则 THRESHOLD_CONFIG.pattern &gt; 标准条目 REGEX_PATTERN；两者皆无则不检查。</p>
     */
    public static final String ISSUE_TYPE_FORMAT = "FORMAT";
    /**
     * 问题类型：量级突变（A4）。
     * <p>基于 {@code TABLE_GROWTH_SNAPSHOT} 最近两个有值快照比较表行数变化，
     * 变化率超过阈值且绝对增量达标时报告。整改模式为 L3（仅告警，不强制整改）。</p>
     */
    public static final String ISSUE_TYPE_VOLUME_ANOMALY = "VOLUME_ANOMALY";

    /**
     * 问题类型：缺少主键（表无 PRIMARY KEY 约束）。
     *
     * <p>【S1 新增】此前监控条目的 {@code CHECK_ITEMS} 已声明该检查项（567 条表级条目，
     * 与 MISSING_COMMENT 同批），但规则表无对应 {@code RULE_TYPE}，
     * 导致引擎 {@code ruleMap.get()} 取不到规则而 <b>静默不执行</b>。本次补齐实现使其真正生效。</p>
     */
    public static final String ISSUE_TYPE_MISSING_PRIMARY_KEY = "MISSING_PRIMARY_KEY";

    /**
     * 问题类型：缺少注释（表级无表注释）。
     *
     * <p>【S1 新增】原因同 {@link #ISSUE_TYPE_MISSING_PRIMARY_KEY}。
     * 当前仅做 <b>表级</b>注释缺失检查；列级注释缺失因问题量级过大
     * （574 张表 × 平均十余列）暂不纳入，如需可通过条目按字段级声明后再扩展。</p>
     */
    public static final String ISSUE_TYPE_MISSING_COMMENT = "MISSING_COMMENT";

    /** 变更类型：新增字段 */
    public static final String CHANGE_TYPE_ADD_COLUMN = "ADD_COLUMN";
    /** 变更类型：删除字段 */
    public static final String CHANGE_TYPE_DROP_COLUMN = "DROP_COLUMN";
    /** 变更类型：修改字段 */
    public static final String CHANGE_TYPE_MODIFY_COLUMN = "MODIFY_COLUMN";
    /** 变更类型：修改字段类型 */
    public static final String CHANGE_TYPE_MODIFY_TYPE = "MODIFY_TYPE";
    /** 变更类型：重命名字段 */
    public static final String CHANGE_TYPE_RENAME_COLUMN = "RENAME_COLUMN";
    /** 变更类型：新增表 */
    public static final String CHANGE_TYPE_ADD_TABLE = "ADD_TABLE";
    /** 变更类型：删除表 */
    public static final String CHANGE_TYPE_DROP_TABLE = "DROP_TABLE";
    /** 变更类型：新增索引 */
    public static final String CHANGE_TYPE_ADD_INDEX = "ADD_INDEX";

    /** 关系状态：已审批通过 */
    public static final String RELATION_STATUS_APPROVED = "APPROVED";
    /** 关系状态：待处理 */
    public static final String RELATION_STATUS_PENDING = "PENDING";
    /** 关系状态：待审查 */
    public static final String RELATION_STATUS_PENDING_REVIEW = "PENDING_REVIEW";
    /** 关系状态：已拒绝 */
    public static final String RELATION_STATUS_REJECTED = "REJECTED";
    /** 关系状态：已删除 */
    public static final String RELATION_STATUS_DELETED = "DELETED";

    /** API 状态：待审批 */
    public static final String API_STATUS_PENDING = "PENDING";
    /** API 状态：草稿 */
    public static final String API_STATUS_DRAFT = "DRAFT";
    /** API 状态：已审批（待发布） */
    public static final String API_STATUS_APPROVED = "APPROVED";
    /** API 状态：已发布（对外服务中） */
    public static final String API_STATUS_PUBLISHED = "PUBLISHED";
    /** API 状态：已拒绝 */
    public static final String API_STATUS_REJECTED = "REJECTED";
    /** API 状态：已停用 */
    public static final String API_STATUS_DEPRECATED = "DEPRECATED";

    /** API 模式：单表/视图 */
    public static final String API_MODE_VIEW = "VIEW";
    /** API 模式：多表 JOIN */
    public static final String API_MODE_MULTI_TABLE = "MULTI_TABLE";

    /** 审查操作：通过（小写） */
    public static final String REVIEW_ACTION_APPROVE = "approve";
    /** 审查操作：拒绝（小写） */
    public static final String REVIEW_ACTION_REJECT = "reject";
    /** 审查操作：新增 */
    public static final String REVIEW_ACTION_ADD = "add";
    /** 审查操作：通过（大写） */
    public static final String REVIEW_ACTION_APPROVE_UPPER = "APPROVE";
    /** 审查操作：拒绝（大写） */
    public static final String REVIEW_ACTION_REJECT_UPPER = "REJECT";

    /** 血缘方向：上游 */
    public static final String DIRECTION_UPSTREAM = "upstream";
    /** 血缘方向：下游 */
    public static final String DIRECTION_DOWNSTREAM = "downstream";

    /** 影响级别：高 */
    public static final String IMPACT_LEVEL_HIGH = "HIGH";
    /** 影响级别：中 */
    public static final String IMPACT_LEVEL_MEDIUM = "MEDIUM";
    /** 影响级别：低 */
    public static final String IMPACT_LEVEL_LOW = "LOW";
    /** 影响级别：无 */
    public static final String IMPACT_LEVEL_NONE = "NONE";

    /** 数据来源：自动发现 */
    public static final String SOURCE_AUTO = "AUTO";
    /** 数据来源：手动配置 */
    public static final String SOURCE_MANUAL = "MANUAL";

    /** 数据类型：NUMBER（Oracle数值类型） */
    public static final String NUMBER_TYPE = "NUMBER";
    /** 数据类型：INTEGER（整数类型） */
    public static final String INTEGER_TYPE = "INTEGER";
    /** 数据类型：INT（整数类型） */
    public static final String INT_TYPE = "INT";
    /** 数据类型：DECIMAL（十进制类型） */
    public static final String DECIMAL_TYPE = "DECIMAL";
    /** 数据类型：NUMERIC（数值类型） */
    public static final String NUMERIC_TYPE = "NUMERIC";
    /** 数据类型：FLOAT（浮点类型） */
    public static final String FLOAT_TYPE = "FLOAT";
    /** 数据类型：DOUBLE（双精度浮点类型） */
    public static final String DOUBLE_TYPE = "DOUBLE";
    /** 数据类型：REAL（实数类型） */
    public static final String REAL_TYPE = "REAL";

    /** 数据类型：VARCHAR（可变长字符类型） */
    public static final String VARCHAR_TYPE = "VARCHAR";
    /** 数据类型：VARCHAR2（Oracle可变长字符类型） */
    public static final String VARCHAR2_TYPE = "VARCHAR2";
    /** 数据类型：CHAR（定长字符类型） */
    public static final String CHAR_TYPE = "CHAR";
    /** 数据类型：NVARCHAR2（Oracle国家字符集可变长类型） */
    public static final String NVARCHAR2_TYPE = "NVARCHAR2";
    /** 数据类型：NCHAR（国家字符集定长类型） */
    public static final String NCHAR_TYPE = "NCHAR";
    /** 数据类型：CLOB（字符大对象类型） */
    public static final String CLOB_TYPE = "CLOB";
    /** 数据类型：NCLOB（国家字符集大对象类型） */
    public static final String NCLOB_TYPE = "NCLOB";

    /** 数据类型：DATE（日期类型） */
    public static final String DATE_TYPE = "DATE";
    /** 数据类型：TIMESTAMP（时间戳类型） */
    public static final String TIMESTAMP_TYPE = "TIMESTAMP";

    /** 操作结果：成功 */
    public static final String RESULT_SUCCESS = "SUCCESS";
    /** 操作结果：失败 */
    public static final String RESULT_FAIL = "FAIL";

    /** 响应结果键名：成功标识 */
    public static final String RESP_SUCCESS = "success";
    /** 响应结果键名：数据 */
    public static final String RESP_DATA = "data";
    /** 响应结果键名：消息 */
    public static final String RESP_MESSAGE = "message";

    /** 通用字段名：ID（驼峰命名） */
    public static final String ID = "id";
    /** 通用列名：ID（大写下划线命名） */
    public static final String ID_COLUMN = "ID";
    /** 通用字段名：状态 */
    public static final String STATUS = "status";
    /** 通用字段名：表名 */
    public static final String TABLE_NAME = "tableName";
    /** 通用字段名：字段名 */
    public static final String COLUMN_NAME = "columnName";
    /** 通用字段名：表空间 */
    public static final String TABLESPACE = "tablespace";
    /** 通用字段名：深度（血缘追踪深度） */
    public static final String DEPTH = "depth";
    /** 通用字段名：是否循环（血缘分析中检测循环引用） */
    public static final String IS_CYCLE = "isCycle";

    /** ID后缀：_ID（用于外键字段命名约定检测） */
    public static final String ID_SUFFIX = "_ID";
    /** 主键后缀：_PK（用于主键命名约定检测） */
    public static final String PK_SUFFIX = "_PK";

    /** 检查结果：通过 */
    public static final String CHECK_RESULT_PASSED = "PASSED";
    /** 检查结果：降级 */
    public static final String CHECK_RESULT_DEGRADED = "DEGRADED";

    /** 审计操作：删除 */
    public static final String AUDIT_ACTION_DELETE = "delete";
    /** 审计操作：恢复 */
    public static final String AUDIT_ACTION_RESTORE = "restore";
    /** 审计操作：恢复到待处理状态 */
    public static final String AUDIT_ACTION_RESTORE_TO_PENDING = "restore_to_pending";
    /** 审计操作：编辑 */
    public static final String AUDIT_ACTION_EDIT = "edit";
    /** 审计操作：导入 */
    public static final String AUDIT_ACTION_IMPORT = "import";

    /** 关系来源：外键约束（从数据库元数据读取） */
    public static final String SOURCE_FK_CONSTRAINT = "FK_CONSTRAINT";
    /** 关系来源：自动发现（算法自动发现） */
    public static final String SOURCE_AUTO_DISCOVER = "AUTO_DISCOVER";
    /** 关系来源：SQL脚本解析（从ETL的INSERT INTO...SELECT提取） */
    public static final String SOURCE_SQL_PARSE = "SQL_PARSE";

    /** 默认表空间：USERS */
    public static final String DEFAULT_TABLESPACE = "USERS";

    /** 字符串常量："1" */
    public static final String STRING_ONE = "1";
    /** 字符串常量："0" */
    public static final String STRING_ZERO = "0";
    /** 字符串常量："true" */
    public static final String STRING_TRUE = "true";
    /** 字符串常量："false" */
    public static final String STRING_FALSE = "false";
}
