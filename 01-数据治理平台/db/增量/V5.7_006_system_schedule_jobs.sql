-- =====================================================================
-- 系统设置 → 调度管理：登记 6 个真实定时任务（P1-1 配套）
--
-- 背景：调度基于 Spring @Scheduled，cron 在 application.properties（datagov.*.cron）；
--       SYSTEM_SCHEDULE 只承担「展示 + 启停开关 + 最近执行时间」。
--       原先表内无记录，系统设置页看不到任务；本脚本幂等登记（已存在则跳过）。
--
-- 说明：插入后 ENABLED=1（启用）。若需要停用，在系统设置页关闭即可——
--       2026-11-07 起该开关会真正拦截任务执行（SchedulerControlService）。
-- =====================================================================

MERGE INTO SYSTEM_SCHEDULE t
USING (SELECT 'SCHEMA_MONITOR_DAILY' AS JOB_NAME FROM DUAL) s
ON (t.JOB_NAME = s.JOB_NAME)
WHEN NOT MATCHED THEN
    INSERT (JOB_NAME, JOB_TITLE, DESCRIPTION, ENABLED)
    VALUES ('SCHEMA_MONITOR_DAILY', '元数据采集与结构变更检查',
            '每日采集表结构并与快照比对；新增表自动登记到元数据工作台', 1);

MERGE INTO SYSTEM_SCHEDULE t
USING (SELECT 'QUALITY_SAMPLING' AS JOB_NAME FROM DUAL) s
ON (t.JOB_NAME = s.JOB_NAME)
WHEN NOT MATCHED THEN
    INSERT (JOB_NAME, JOB_TITLE, DESCRIPTION, ENABLED)
    VALUES ('QUALITY_SAMPLING', '质量抽样规则扫描',
            '每 5 分钟扫描启用的抽样规则并按频率执行', 1);

MERGE INTO SYSTEM_SCHEDULE t
USING (SELECT 'ALERT_RULE_EVAL' AS JOB_NAME FROM DUAL) s
ON (t.JOB_NAME = s.JOB_NAME)
WHEN NOT MATCHED THEN
    INSERT (JOB_NAME, JOB_TITLE, DESCRIPTION, ENABLED)
    VALUES ('ALERT_RULE_EVAL', '预警规则评估',
            '每 30 分钟评估启用的预警规则并生成预警', 1);

MERGE INTO SYSTEM_SCHEDULE t
USING (SELECT 'GOVERNANCE_SCORE_GLOBAL' AS JOB_NAME FROM DUAL) s
ON (t.JOB_NAME = s.JOB_NAME)
WHEN NOT MATCHED THEN
    INSERT (JOB_NAME, JOB_TITLE, DESCRIPTION, ENABLED)
    VALUES ('GOVERNANCE_SCORE_GLOBAL', '全局治理评分',
            '每日 02:00 计算全局治理评分快照', 1);

MERGE INTO SYSTEM_SCHEDULE t
USING (SELECT 'GOVERNANCE_SCORE_DEPT' AS JOB_NAME FROM DUAL) s
ON (t.JOB_NAME = s.JOB_NAME)
WHEN NOT MATCHED THEN
    INSERT (JOB_NAME, JOB_TITLE, DESCRIPTION, ENABLED)
    VALUES ('GOVERNANCE_SCORE_DEPT', '部门治理评分',
            '每日 02:00 计算部门维度治理评分快照', 1);

MERGE INTO SYSTEM_SCHEDULE t
USING (SELECT 'TABLE_GROWTH_SNAPSHOT' AS JOB_NAME FROM DUAL) s
ON (t.JOB_NAME = s.JOB_NAME)
WHEN NOT MATCHED THEN
    INSERT (JOB_NAME, JOB_TITLE, DESCRIPTION, ENABLED)
    VALUES ('TABLE_GROWTH_SNAPSHOT', '数据量快照采集',
            '每日 04:00 采集表数据量快照，供增长趋势与高增长预警使用', 1);

COMMIT;

-- 核对
-- SELECT JOB_NAME, JOB_TITLE, ENABLED, LAST_RUN_TIME FROM SYSTEM_SCHEDULE ORDER BY JOB_NAME;
