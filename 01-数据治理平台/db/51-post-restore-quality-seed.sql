-- ============================================================
--  CPS_FORM Oracle XE 空库初始化 · 第 6 步：数据质量平台种子数据（幂等）
--
--  执行时机：紧接 50-post-restore-standard-seed.sql 之后（entrypoint 按文件名字典序执行）。
--  执行身份：sqlplus / as sysdba（本文件 ALTER SESSION 切到 XEPDB1 + DATA_GOVERNANCE）。
--  字符集：容器 NLS_LANG=.AL32UTF8，本文件为 UTF-8，中文 literal 直接写入不会乱码。
--
--  ★ 依赖关系（为什么必须排在 50 之后）：
--    字段级监控条目的来源是「绑定了标准条目的字段」
--    （QUALITY_MONITOR_ITEM.SOURCE_TYPE='STANDARD_FIELD'
--      ← DATA_STANDARD_BINDING × DATA_STANDARD_ITEM，即 50 脚本写入的内容）。
--    50 未跑 → 字段级条目一条都生成不出来。
--
--  ★ 为什么需要这一步（2026-09-20 实测）：
--    QUALITY_CHECK_RULE / QUALITY_MONITOR_ITEM / QUALITY_EXCLUDE_RULE / QUALITY_OWNER_DEPT_MAP
--    / PROFILE_METRIC_DEF 在 dump 里全是 0 行，相关序列 LAST_NUMBER 都是 1（从未写入）。
--    后果：「数据质量」6 个栏目里，检查任务/质量问题/整改中心全空；
--          且由于引擎的两条硬约束，即使点「执行检查」也不会有任何结果：
--        (1) 检查规则表为空 → 引擎 ruleMap 取不到规则，静默不执行任何检查
--            （见 QualityCheckService.dispatchRuleCheck：未知规则类型直接 return null）；
--        (2) 监控条目表为空 → 引擎处于 fail-closed，范围过滤后一列都不剩
--            （见 QualityCheckService.applyMonitorCheckItemFilter）。

--  ★ 本环境实测基线（2026-09-20，已与「走 Java 接口 POST /monitor-item/generate」逐行对齐）：
--      监控范围 = CPS5ALL + CPS_MDS（QUALITY_MONITOR_SCOPE 中 SCOPE_TYPE='SCHEMA' 且 ENABLED=1）
--      受控表 720 → 8 条排除规则（逐条命中相加 142，并集去重后实排除 99）→ 609
--      表级监控条目 609 = BOTH 607 + NO_CONFIG 2
--      字段级监控条目 36 = 50 脚本写入的 36 条标准绑定
--      合计 645，ITEM_CODE 全局唯一
--      注：TABLE_RELATION_CONFIG 为 0 行 → cfg 恒空 → 实际不会出现 NO_FK / NONE 型。
--      这些数字若变化，应先去查 QUALITY_MONITOR_SCOPE / QUALITY_EXCLUDE_RULE /
--      DATA_STANDARD_BINDING 的真实内容，而不是修改本文件的期望值。

--  ★ 本文件按【数据质量治理业务顺序】编排：
--      一、排除规则      先排除噪声对象（备份/副本/临时/框架表），它影响后续条目生成范围
--      二、检查规则      引擎的"能查什么"清单，RULE_TYPE 必须与监控条目的 CHECK_ITEMS 同名
--      三、监控条目      引擎的"查哪些对象"清单（字段级来自标准绑定 / 表级来自孤表清单）
--      四、责任人映射    问题派单的兜底归属（按库）
--      五、画像指标      数据画像 / 表详情页的指标定义
--
--  ★ 口径必须与代码一致（不是自创）：
--    - CHECK_ITEMS 与 RULE_TYPE 同名，匹配键是「表空间.表名[.列名]」
--      （QualityCheckService.loadMonitorCheckItemIndex / applyMonitorCheckItemFilter）；
--    - 表空间取 VALUE = ALL_TAB_COLUMNS.TABLESPACE_NAME（CPS5_ALL / CPS_MDS），
--      不是 OWNER（CPS5ALL / CPS_MDS）—— 见 QualityCheckService.schemaOf 的注释；
--    - STANDARD_TYPE → CHECK_ITEMS 映射与 QualityMonitorItemService.checkItemsOfStandard 一致；
--    - 孤表判定与 QualityMonitorItemMapper.findOrphanTables 完全一致；
--    - THRESHOLD_CONFIG 为 JSON：{"threshold": N} / {"threshold": N, "pattern": "正则"}。
--
--  ★ 为什么 QUALITY_EXCLUDE_RULE 在这里用 SQL 预置：
--    该表只被引擎的查询读取（QualityMonitorItemMapper / QualityCheckMapper 的
--    NOT EXISTS (SELECT 1 FROM QUALITY_EXCLUDE_RULE ...)），**全项目没有任何
--    Service/Controller/前端页面可以写入它** —— 不预置就只能手工执行 SQL。
--    排除模式只针对「客观不是数据资产」的对象：备份表、日期后缀副本、临时表、
--    回收站对象、Quartz 调度框架内置表。业务表一张都不排除。
--
--  幂等保证：仅当 QUALITY_CHECK_RULE 为空时写入；已有数据原样跳过，可安全重复执行。
--  序列隔离：种子用 ID 1~999，末尾把相关序列 RESTART START WITH 1000。
--            监控条目例外 —— 它沿用生成器的写法直接取 SEQ_QUALITY_MONITOR_ITEM，
--            与「点击生成监控条目」产出的行完全同类。
-- ============================================================

ALTER SESSION SET CONTAINER = XEPDB1;
ALTER SESSION SET CURRENT_SCHEMA = DATA_GOVERNANCE;

SET DEFINE OFF
SET SERVEROUTPUT ON SIZE UNLIMITED
SET FEEDBACK OFF
SET PAGESIZE 300
SET LINESIZE 200

DECLARE
  v_cnt NUMBER;
BEGIN
  SELECT COUNT(*) INTO v_cnt FROM DATA_GOVERNANCE.QUALITY_CHECK_RULE;
  IF v_cnt > 0 THEN
    DBMS_OUTPUT.PUT_LINE('CPS-INIT[quality]: 已存在 ' || v_cnt || ' 条检查规则，本次跳过（幂等）');
    RETURN;
  END IF;

  -- ==========================================================
  -- 一、噪声对象排除规则 QUALITY_EXCLUDE_RULE（8 条）
  --     MATCH_TYPE='NAME_REGEX'，引擎用 REGEXP_LIKE(TABLE_NAME, PATTERN, 'i') 判定
  --     ★ 必须在生成监控条目之前生效，否则备份表会被当成正式数据资产纳入检查
  -- ==========================================================
  INSERT INTO QUALITY_EXCLUDE_RULE (ID, RULE_NAME, MATCH_TYPE, PATTERN, ENABLED, DESCRIPTION, CREATE_BY, CREATE_TIME, UPDATE_TIME)
    VALUES (1, '排除数据库备份表（YYYYMMDD 后缀）', 'NAME_REGEX', '^.*_BAK_\d{8}$', 1, '形如 XXX_BAK_20260920 的备份表，属变更前快照，不是数据资产', 'admin', SYSDATE, SYSDATE);
  INSERT INTO QUALITY_EXCLUDE_RULE (ID, RULE_NAME, MATCH_TYPE, PATTERN, ENABLED, DESCRIPTION, CREATE_BY, CREATE_TIME, UPDATE_TIME)
    VALUES (2, '排除数据库备份表（_BAK 后缀）', 'NAME_REGEX', '^.*_BAK$', 1, '形如 XXX_BAK 的手工备份表', 'admin', SYSDATE, SYSDATE);
  INSERT INTO QUALITY_EXCLUDE_RULE (ID, RULE_NAME, MATCH_TYPE, PATTERN, ENABLED, DESCRIPTION, CREATE_BY, CREATE_TIME, UPDATE_TIME)
    VALUES (3, '排除日期后缀副本（YYMMDD）', 'NAME_REGEX', '^[A-Z0-9_]+_\d{6}$', 1, '形如 APP_MENU_260211 的按日留档副本', 'admin', SYSDATE, SYSDATE);
  INSERT INTO QUALITY_EXCLUDE_RULE (ID, RULE_NAME, MATCH_TYPE, PATTERN, ENABLED, DESCRIPTION, CREATE_BY, CREATE_TIME, UPDATE_TIME)
    VALUES (4, '排除日期后缀副本（YYYYMMDD）', 'NAME_REGEX', '^[A-Z0-9_]+_\d{8}$', 1, '形如 XXX_20260920 的按日留档副本', 'admin', SYSDATE, SYSDATE);
  INSERT INTO QUALITY_EXCLUDE_RULE (ID, RULE_NAME, MATCH_TYPE, PATTERN, ENABLED, DESCRIPTION, CREATE_BY, CREATE_TIME, UPDATE_TIME)
    VALUES (5, '排除临时表', 'NAME_REGEX', '^(TMP|TEMP)', 1, 'TMP_ / TEMP_ 前缀的过程性中间表', 'admin', SYSDATE, SYSDATE);
  INSERT INTO QUALITY_EXCLUDE_RULE (ID, RULE_NAME, MATCH_TYPE, PATTERN, ENABLED, DESCRIPTION, CREATE_BY, CREATE_TIME, UPDATE_TIME)
    VALUES (6, '排除复制/历史/测试副本', 'NAME_REGEX', '_(COPY|OLD|NEW|TEST|TMP|TEMP)[0-9]*$', 1, '表名以 _COPY / _OLD / _NEW / _TEST 等结尾的副本表', 'admin', SYSDATE, SYSDATE);
  INSERT INTO QUALITY_EXCLUDE_RULE (ID, RULE_NAME, MATCH_TYPE, PATTERN, ENABLED, DESCRIPTION, CREATE_BY, CREATE_TIME, UPDATE_TIME)
    VALUES (7, '排除 Quartz 调度框架内置表', 'NAME_REGEX', '^QRTZ_', 1, 'Quartz 定时任务框架自带表（QRTZ_*），由框架自维护，不是业务数据资产', 'admin', SYSDATE, SYSDATE);
  INSERT INTO QUALITY_EXCLUDE_RULE (ID, RULE_NAME, MATCH_TYPE, PATTERN, ENABLED, DESCRIPTION, CREATE_BY, CREATE_TIME, UPDATE_TIME)
    VALUES (8, '排除 Oracle 回收站对象', 'NAME_REGEX', '^BIN\$', 1, 'DROP 后进入回收站的表（BIN$*），非有效对象', 'admin', SYSDATE, SYSDATE);

  -- ==========================================================
  -- 二、检查规则 QUALITY_CHECK_RULE（11 条）
  --     RULE_TYPE 与监控条目 CHECK_ITEMS 同名，引擎按此取用
  --     SEVERITY：HIGH / MEDIUM / LOW
  --     THRESHOLD_CONFIG：{"threshold":N} / {"threshold":N,"pattern":"正则"}
  -- ==========================================================
  -- --- 数据值类（作用于字段级监控条目声明的列）---
  INSERT INTO QUALITY_CHECK_RULE (ID, RULE_NAME, RULE_TYPE, DESCRIPTION, CHECK_LOGIC_DESC, SEVERITY, ENABLED, THRESHOLD_CONFIG, CREATE_BY, CREATE_TIME, UPDATE_TIME)
    VALUES (1, '字段空值率超标检查', 'NULL_RATE', '统计字段 NULL 占比，超过阈值则报告', 'COUNT(col IS NULL)/COUNT(*) * 100 > threshold', 'HIGH', 1, '{"threshold": 30}', 'admin', SYSDATE, SYSDATE);
  INSERT INTO QUALITY_CHECK_RULE (ID, RULE_NAME, RULE_TYPE, DESCRIPTION, CHECK_LOGIC_DESC, SEVERITY, ENABLED, THRESHOLD_CONFIG, CREATE_BY, CREATE_TIME, UPDATE_TIME)
    VALUES (2, '字段命名规范检查', 'NAMING_CONVENTION', '校验字段命名是否符合规范（大写字母开头，仅大写字母/数字/下划线）', 'REGEXP 列名 = ^[A-Z][A-Z0-9_]*$', 'HIGH', 1, NULL, 'admin', SYSDATE, SYSDATE);
  INSERT INTO QUALITY_CHECK_RULE (ID, RULE_NAME, RULE_TYPE, DESCRIPTION, CHECK_LOGIC_DESC, THRESHOLD_CONFIG, SEVERITY, ENABLED, CUSTOM_SQL, CREATE_BY, CREATE_TIME, UPDATE_TIME)
    VALUES (3, '字段格式合规检查', 'FORMAT', '按监控条目绑定标准的正则校验字段取值格式（规则未配 pattern 时回落到标准条目 REGEX_PATTERN）', 'REGEXP_LIKE(col, pattern) 不匹配的行数 > threshold', '{"threshold": 0}', 'HIGH', 1, NULL, 'admin', SYSDATE, SYSDATE);
  INSERT INTO QUALITY_CHECK_RULE (ID, RULE_NAME, RULE_TYPE, DESCRIPTION, CHECK_LOGIC_DESC, THRESHOLD_CONFIG, SEVERITY, ENABLED, CREATE_BY, CREATE_TIME, UPDATE_TIME)
    VALUES (4, '字段值域合规检查', 'VALUE_RANGE', '校验字段取值是否落在标准定义的枚举值域 / 数值区间内（依据优先取监控条目绑定的标准）', 'col NOT IN (标准枚举) 或 col NOT BETWEEN (min,max) 的行数 > threshold', '{"threshold": 0}', 'HIGH', 1, 'admin', SYSDATE, SYSDATE);
  INSERT INTO QUALITY_CHECK_RULE (ID, RULE_NAME, RULE_TYPE, DESCRIPTION, CHECK_LOGIC_DESC, SEVERITY, ENABLED, CUSTOM_SQL, CREATE_BY, CREATE_TIME, UPDATE_TIME)
    VALUES (5, '构型启用标识合法性校验', 'CUSTOM_SQL', '构型启用标识（CPS_STRU.INUSE）仅允许 1（启用）/ 0（禁用），其余取值均为非法', 'SELECT ... FROM CPS5ALL.CPS_STRU WHERE INUSE NOT IN (''0'',''1'')', 'HIGH', 1,
            'SELECT ''CPS_STRU'' AS TABLE_NAME, ''INUSE'' AS COLUMN_NAME, INUSE AS BAD_VALUE, COUNT(*) AS CNT FROM CPS5ALL.CPS_STRU WHERE INUSE NOT IN (''0'',''1'') GROUP BY INUSE',
            'admin', SYSDATE, SYSDATE);
  INSERT INTO QUALITY_CHECK_RULE (ID, RULE_NAME, RULE_TYPE, DESCRIPTION, CHECK_LOGIC_DESC, COLUMN_PATTERN, SEVERITY, ENABLED, CREATE_BY, CREATE_TIME, UPDATE_TIME)
    VALUES (6, '缺少外键检查', 'MISSING_FOREIGN_KEY', '按 _ID 命名约定识别的外键字段，若未建立实际外键约束且无已审批关系配置则报告', '列名匹配 pattern 且 ALL_CONS_COLUMNS 无 R 型约束且无 APPROVED 关系配置', '_ID$', 'MEDIUM', 1, 'admin', SYSDATE, SYSDATE);
  INSERT INTO QUALITY_CHECK_RULE (ID, RULE_NAME, RULE_TYPE, DESCRIPTION, CHECK_LOGIC_DESC, SEVERITY, ENABLED, CREATE_BY, CREATE_TIME, UPDATE_TIME)
    VALUES (7, '重复率超标检查', 'DUPLICATE_RATE', '统计字段重复值占比，超过阈值则报告（默认 5%）', '重复值行数 / 总行数 * 100 > threshold', 'MEDIUM', 1, 'admin', SYSDATE, SYSDATE);
  -- --- 结构类（作用于表级监控条目声明的表）---
  INSERT INTO QUALITY_CHECK_RULE (ID, RULE_NAME, RULE_TYPE, DESCRIPTION, CHECK_LOGIC_DESC, SEVERITY, ENABLED, CREATE_BY, CREATE_TIME, UPDATE_TIME)
    VALUES (8, '孤立表检查', 'ORPHAN_TABLE', '既无关系配置也无真实外键约束的表，与其它表无任何关联', 'ALL_TABLES 中判定 orphanType = BOTH 的表', 'MEDIUM', 1, 'admin', SYSDATE, SYSDATE);
  INSERT INTO QUALITY_CHECK_RULE (ID, RULE_NAME, RULE_TYPE, DESCRIPTION, CHECK_LOGIC_DESC, SEVERITY, ENABLED, CREATE_BY, CREATE_TIME, UPDATE_TIME)
    VALUES (9, '缺少主键检查', 'MISSING_PRIMARY_KEY', '表未定义 PRIMARY KEY 约束', 'ALL_CONSTRAINTS 中无 CONSTRAINT_TYPE=''P'' 的表', 'HIGH', 1, 'admin', SYSDATE, SYSDATE);
  INSERT INTO QUALITY_CHECK_RULE (ID, RULE_NAME, RULE_TYPE, DESCRIPTION, CHECK_LOGIC_DESC, SEVERITY, ENABLED, CREATE_BY, CREATE_TIME, UPDATE_TIME)
    VALUES (10, '缺少表注释检查', 'MISSING_COMMENT', '表未定义 COMMENT（表级；列级注释因问题量级过大暂不纳入）', 'ALL_TAB_COMMENTS 中 COMMENTS 为空的表', 'LOW', 1, 'admin', SYSDATE, SYSDATE);
  INSERT INTO QUALITY_CHECK_RULE (ID, RULE_NAME, RULE_TYPE, DESCRIPTION, CHECK_LOGIC_DESC, SEVERITY, ENABLED, CREATE_BY, CREATE_TIME, UPDATE_TIME)
    VALUES (11, '缺少索引检查', 'MISSING_INDEX', '已被外键引用的字段未建立索引，可能导致关联查询全表扫描', '外键列不在 ALL_IND_COLUMNS 中', 'LOW', 1, 'admin', SYSDATE, SYSDATE);

  -- ==========================================================
  -- 三、监控条目 QUALITY_MONITOR_ITEM
  --     ★ 等价复现 QualityMonitorItemService.generate() 的产出，
  --       口径与 QualityMonitorItemMapper.findStandardFields / findOrphanTables 一致。
  --       用 INSERT..SELECT 而非内嵌数百条 VALUES，是为了让脚本随库内对象自解释。
  --
  --     3.1 字段级（SOURCE_TYPE='STANDARD_FIELD'）—— 来源：标准绑定 × 标准条目
  --         CHECK_ITEMS 由 STANDARD_TYPE 映射，与 checkItemsOfStandard 完全一致；
  --         STANDARD_TYPE 为 LENGTH/UNIQUE/DEFAULT/PRECISION/BUSINESS 时无对应检查项，
  --         CHECK_ITEMS 落 NULL（Oracle 空串即 NULL）→ 引擎不会据此触发检查，仅作清单留痕。
  --         ★ REMARK 落 NULL：buildStandardItems 并没有调用 setRemark()，
  --           即「点生成」产出的字段级条目备注本来就是空的。此处不自行编写备注文案，
  --           否则用户点一次「生成监控条目」备注就会被清掉，属隐藏的不一致。
  -- ==========================================================
  INSERT INTO QUALITY_MONITOR_ITEM (
      ID, ITEM_CODE, SOURCE_TYPE, TABLE_OWNER, TABLE_NAME, COLUMN_NAME, TABLESPACE_NAME,
      STANDARD_ITEM_ID, STANDARD_TYPE, ORPHAN_TYPE, CHECK_ITEMS, SCOPE_LEVEL,
      STATUS, AUTO_GENERATED, REMARK, CREATE_BY, CREATE_TIME, UPDATE_TIME)
  SELECT SEQ_QUALITY_MONITOR_ITEM.NEXTVAL,
         'STANDARD_FIELD:' || t.OWNER || ':' || b.TABLE_NAME || ':' || b.COLUMN_NAME || ':' || i.ID,
         'STANDARD_FIELD', t.OWNER, b.TABLE_NAME, b.COLUMN_NAME, b.TABLESPACE_NAME,
         i.ID, i.STANDARD_TYPE, NULL,
         CASE i.STANDARD_TYPE
           WHEN 'NULLABLE' THEN 'NULL_RATE'
           WHEN 'FORMAT'   THEN 'FORMAT'
           WHEN 'DOMAIN'   THEN 'VALUE_RANGE'
           WHEN 'RELATION' THEN 'MISSING_FOREIGN_KEY'
           WHEN 'NAMING'   THEN 'NAMING_CONVENTION'
           WHEN 'CUSTOM'   THEN 'CUSTOM_SQL'
           ELSE NULL
         END,
         'COLUMN', 'ENABLED', 1, NULL,
         NVL(b.CREATE_BY, 'admin'), SYSDATE, SYSDATE
    FROM DATA_STANDARD_BINDING b
    JOIN DATA_STANDARD_ITEM i ON i.ID = b.ITEM_ID
    JOIN ALL_TABLES t ON t.TABLE_NAME = b.TABLE_NAME
                     AND t.TABLESPACE_NAME = b.TABLESPACE_NAME
   WHERE NOT EXISTS (
           SELECT 1 FROM QUALITY_MONITOR_ITEM m
            WHERE m.ITEM_CODE = 'STANDARD_FIELD:' || t.OWNER || ':' || b.TABLE_NAME
                              || ':' || b.COLUMN_NAME || ':' || i.ID);

  -- ==========================================================
  --     3.2 表级（SOURCE_TYPE='ORPHAN_TABLE'）—— 来源：孤表清单
  --         判定与 findOrphanTables 一致：
  --           cfg = TABLE_RELATION_CONFIG 中 STATUS='APPROVED' 涉及的子表/父表
  --           fk  = 有 R 型外键约束的表 ∪ 被外键引用的表
  --           orphanType: 有 cfg 无 fk → NO_FK；无 cfg 有 fk → NO_CONFIG；两者皆无 → BOTH
  --         仅剔除「既有关系配置又有真实外键」的表（orphanType='NONE'）。
  --         ★ 口径出处（QualityMonitorItemMapper.findOrphanTables 的 WHERE 尾条件，逐字对照）：
  --             AND ( NOT EXISTS (SELECT 1 FROM cfg WHERE cfg.T = t.TABLE_NAME)
  --                OR NOT EXISTS (SELECT 1 FROM fk  WHERE fk.T  = t.TABLE_NAME) )
  --           该条件等价于「orphanType <> 'NONE'」，因此 NO_CONFIG / NO_FK / BOTH 三类**全部纳入**。
  --           2026-09-20 实测教训：初版误写成 OT IN ('NO_FK','BOTH')，漏掉 NO_CONFIG，
  --           表级条目少 2 条（609 → 607）。以「走 Java 接口生成」的结果为基准对齐。
  --           注：本环境 TABLE_RELATION_CONFIG 为 0 行 → cfg 恒空 → 实际只会出现
  --               BOTH（无外键）与 NO_CONFIG（有外键无配置）两类，NO_FK / NONE 不会出现。
  -- ==========================================================
  INSERT INTO QUALITY_MONITOR_ITEM (
      ID, ITEM_CODE, SOURCE_TYPE, TABLE_OWNER, TABLE_NAME, COLUMN_NAME, TABLESPACE_NAME,
      STANDARD_ITEM_ID, STANDARD_TYPE, ORPHAN_TYPE, CHECK_ITEMS, SCOPE_LEVEL,
      STATUS, AUTO_GENERATED, REMARK, CREATE_BY, CREATE_TIME, UPDATE_TIME)
  WITH cfg AS (
    SELECT DISTINCT T FROM (
      SELECT CHILD_TABLE  AS T FROM TABLE_RELATION_CONFIG WHERE STATUS = 'APPROVED'
      UNION
      SELECT PARENT_TABLE AS T FROM TABLE_RELATION_CONFIG WHERE STATUS = 'APPROVED'
    )
  ),
  fk AS (
    SELECT DISTINCT TABLE_NAME AS T FROM ALL_CONSTRAINTS WHERE CONSTRAINT_TYPE = 'R'
    UNION
    SELECT DISTINCT c.TABLE_NAME
      FROM ALL_CONSTRAINTS r
      JOIN ALL_CONSTRAINTS c ON c.CONSTRAINT_NAME = r.R_CONSTRAINT_NAME
                            AND c.OWNER = r.OWNER
     WHERE r.CONSTRAINT_TYPE = 'R'
  ),
  base AS (
    SELECT t.OWNER, t.TABLE_NAME, COALESCE(t.TABLESPACE_NAME, '') AS TS,
           CASE
             WHEN EXISTS (SELECT 1 FROM cfg WHERE cfg.T = t.TABLE_NAME) THEN
                  CASE WHEN EXISTS (SELECT 1 FROM fk WHERE fk.T = t.TABLE_NAME)
                       THEN 'NONE' ELSE 'NO_FK' END
             ELSE CASE WHEN EXISTS (SELECT 1 FROM fk WHERE fk.T = t.TABLE_NAME)
                       THEN 'NO_CONFIG' ELSE 'BOTH' END
           END AS OT
      FROM ALL_TABLES t
     WHERE t.OWNER IN (SELECT SCOPE_NAME FROM QUALITY_MONITOR_SCOPE
                        WHERE SCOPE_TYPE = 'SCHEMA' AND ENABLED = 1)
       AND t.TEMPORARY = 'N'
       AND t.TABLE_NAME NOT LIKE 'BIN$%'
       AND NOT EXISTS (
             SELECT 1 FROM QUALITY_EXCLUDE_RULE r
              WHERE r.MATCH_TYPE = 'NAME_REGEX' AND r.ENABLED = 1
                AND REGEXP_LIKE(t.TABLE_NAME, r.PATTERN, 'i'))
  )
  SELECT SEQ_QUALITY_MONITOR_ITEM.NEXTVAL,
         'ORPHAN_TABLE:' || b.OWNER || ':' || b.TABLE_NAME,
         'ORPHAN_TABLE', b.OWNER, b.TABLE_NAME, NULL, b.TS,
         NULL, NULL, b.OT,
         CASE b.OT
           WHEN 'NO_CONFIG' THEN 'RELATION_CONFIG_MISSING'
           WHEN 'NO_FK'     THEN 'MISSING_FOREIGN_KEY'
           WHEN 'BOTH'      THEN 'ORPHAN_TABLE,MISSING_PRIMARY_KEY,MISSING_COMMENT'
           ELSE 'ORPHAN_TABLE'
         END,
         'TABLE', 'ENABLED', 1,
         CASE b.OT
           WHEN 'NO_CONFIG' THEN '无关系配置'
           WHEN 'NO_FK'     THEN '无真实外键'
           WHEN 'BOTH'      THEN '既无配置也无外键'
           ELSE b.OT
         END,
         'admin', SYSDATE, SYSDATE
    FROM base b
   WHERE b.OT <> 'NONE'
     AND NOT EXISTS (
           SELECT 1 FROM QUALITY_MONITOR_ITEM m
            WHERE m.ITEM_CODE = 'ORPHAN_TABLE:' || b.OWNER || ':' || b.TABLE_NAME);

  -- ==========================================================
  -- 四、责任人映射 QUALITY_OWNER_DEPT_MAP（按库兜底）
  --     派单归属优先级：TABLE_BUSINESS_META（按表名，最精确）
  --                  → QUALITY_OWNER_DEPT_MAP（按库，兜底）
  -- ==========================================================
  INSERT INTO QUALITY_OWNER_DEPT_MAP (ID, OWNER_NAME, DEPT_NAME, ASSIGNEE, CONTACT, REMARK, ENABLED, CREATE_BY, CREATE_TIME, UPDATE_TIME)
    VALUES (1, 'CPS5ALL', '制造运营平台数据组', '黄俊虎', 'hwangjunhu@example.com', 'CPS5 制造运营平台（CPS5ALL）主数据与流程数据的治理责任人', 1, 'admin', SYSDATE, SYSDATE);
  INSERT INTO QUALITY_OWNER_DEPT_MAP (ID, OWNER_NAME, DEPT_NAME, ASSIGNEE, CONTACT, REMARK, ENABLED, CREATE_BY, CREATE_TIME, UPDATE_TIME)
    VALUES (2, 'CPS_MDS', '主数据管理组', '黄俊虎', 'hwangjunhu@example.com', 'CPS_MDS 主数据库（物料/BOM/供应商/客户）的治理责任人', 1, 'admin', SYSDATE, SYSDATE);
  INSERT INTO QUALITY_OWNER_DEPT_MAP (ID, OWNER_NAME, DEPT_NAME, ASSIGNEE, CONTACT, REMARK, ENABLED, CREATE_BY, CREATE_TIME, UPDATE_TIME)
    VALUES (3, 'LCQD', '数据仓库建设组', '黄俊虎', 'hwangjunhu@example.com', 'LCQD 落地层（物理模型发布生成）的治理责任人', 0, 'admin', SYSDATE, SYSDATE);

  -- ==========================================================
  -- 五、画像指标 PROFILE_METRIC_DEF（5 条）
  --     占位符约定 ${TABLE_NAME} / ${COLUMN_NAME}（与前端既有指标定义一致）
  -- ==========================================================
  INSERT INTO PROFILE_METRIC_DEF (ID, METRIC_CODE, METRIC_NAME, METRIC_TYPE, METRIC_DESC, SQL_TEMPLATE, RESULT_TYPE, APPLY_DATA_TYPE, SORT_ORDER, ENABLED, CREATE_BY, CREATE_TIME, UPDATE_TIME)
    VALUES (1, 'TABLE_ROW_COUNT', '表行数', 'table', '统计表的记录总数', 'SELECT COUNT(*) FROM ${TABLE_NAME}', '数值', '数值', 1, 1, 'admin', SYSDATE, SYSDATE);
  INSERT INTO PROFILE_METRIC_DEF (ID, METRIC_CODE, METRIC_NAME, METRIC_TYPE, METRIC_DESC, SQL_TEMPLATE, RESULT_TYPE, APPLY_DATA_TYPE, SORT_ORDER, ENABLED, CREATE_BY, CREATE_TIME, UPDATE_TIME)
    VALUES (2, 'NULL_RATE', '空值率', 'column', '统计字段空值比例', 'SELECT ROUND(COUNT(CASE WHEN ${COLUMN_NAME} IS NULL THEN 1 END)/COUNT(*)*100, 2) FROM ${TABLE_NAME}', '百分比', '数值', 2, 1, 'admin', SYSDATE, SYSDATE);
  INSERT INTO PROFILE_METRIC_DEF (ID, METRIC_CODE, METRIC_NAME, METRIC_TYPE, METRIC_DESC, SQL_TEMPLATE, RESULT_TYPE, APPLY_DATA_TYPE, SORT_ORDER, ENABLED, CREATE_BY, CREATE_TIME, UPDATE_TIME)
    VALUES (3, 'DISTINCT_COUNT', '唯一值数量', 'column', '统计字段去重后的值个数', 'SELECT COUNT(DISTINCT ${COLUMN_NAME}) FROM ${TABLE_NAME}', '数值', '数值', 3, 1, 'admin', SYSDATE, SYSDATE);
  INSERT INTO PROFILE_METRIC_DEF (ID, METRIC_CODE, METRIC_NAME, METRIC_TYPE, METRIC_DESC, SQL_TEMPLATE, RESULT_TYPE, APPLY_DATA_TYPE, SORT_ORDER, ENABLED, CREATE_BY, CREATE_TIME, UPDATE_TIME)
    VALUES (4, 'MAX_VALUE', '最大值', 'column', '获取字段最大值', 'SELECT MAX(${COLUMN_NAME}) FROM ${TABLE_NAME}', '数值', '数值', 4, 1, 'admin', SYSDATE, SYSDATE);
  INSERT INTO PROFILE_METRIC_DEF (ID, METRIC_CODE, METRIC_NAME, METRIC_TYPE, METRIC_DESC, SQL_TEMPLATE, RESULT_TYPE, APPLY_DATA_TYPE, SORT_ORDER, ENABLED, CREATE_BY, CREATE_TIME, UPDATE_TIME)
    VALUES (5, 'DATA_FRESHNESS', '数据新鲜度', 'table', '记录表最近一次更新距今的小时数', 'SELECT MAX(UPDATE_TIME) FROM ${TABLE_NAME}', '时间', '数值', 5, 1, 'admin', SYSDATE, SYSDATE);

  -- ==========================================================
  -- 序列隔离：种子占用 1~999，后续界面新建从 1000 起
  -- （监控条目沿用生成器写法取序列，故不 RESTART）
  -- ==========================================================
  EXECUTE IMMEDIATE 'ALTER SEQUENCE SEQ_QUALITY_CHECK_RULE RESTART START WITH 1000';
  EXECUTE IMMEDIATE 'ALTER SEQUENCE SEQ_QUALITY_OWNER_DEPT_MAP RESTART START WITH 1000';
  EXECUTE IMMEDIATE 'ALTER SEQUENCE SEQ_PROFILE_METRIC_DEF RESTART START WITH 1000';
  EXECUTE IMMEDIATE 'ALTER SEQUENCE SEQ_QUALITY_ISSUE RESTART START WITH 1000';
  EXECUTE IMMEDIATE 'ALTER SEQUENCE SEQ_QUALITY_CHECK_TASK RESTART START WITH 1000';
  EXECUTE IMMEDIATE 'ALTER SEQUENCE SEQ_QUALITY_FIX_ORDER RESTART START WITH 1000';
  EXECUTE IMMEDIATE 'ALTER SEQUENCE SEQ_QUALITY_FIX_SCRIPT RESTART START WITH 1000';
  EXECUTE IMMEDIATE 'ALTER SEQUENCE SEQ_QUALITY_ISSUE_LOG RESTART START WITH 1000';

  DBMS_OUTPUT.PUT_LINE('CPS-INIT[quality]: 种子数据写入完成 '
    || '(排除规则 8 / 检查规则 11 / 责任人映射 3 / 画像指标 5 + 监控条目按依赖生成)');

EXCEPTION
  WHEN OTHERS THEN
    DBMS_OUTPUT.PUT_LINE('CPS-INIT[quality]: 种子数据写入失败 -> ' || SQLERRM);
    RAISE;
END;
/

COMMIT;

PROMPT === 数据质量种子自检（期望：8 / 11 / 3 / 5）===
COL ITEM FOR A28
SELECT 'QUALITY_EXCLUDE_RULE' AS ITEM, COUNT(*) AS CNT FROM DATA_GOVERNANCE.QUALITY_EXCLUDE_RULE
UNION ALL SELECT 'QUALITY_CHECK_RULE', COUNT(*) FROM DATA_GOVERNANCE.QUALITY_CHECK_RULE
UNION ALL SELECT 'QUALITY_OWNER_DEPT_MAP', COUNT(*) FROM DATA_GOVERNANCE.QUALITY_OWNER_DEPT_MAP
UNION ALL SELECT 'PROFILE_METRIC_DEF', COUNT(*) FROM DATA_GOVERNANCE.PROFILE_METRIC_DEF;

PROMPT
PROMPT === 监控条目（字段级 / 表级，期望 36 / 609 且 ITEM_CODE 无重复）===
SELECT SOURCE_TYPE AS ITEM, COUNT(*) AS CNT, COUNT(DISTINCT ITEM_CODE) AS DISTINCT_CODE
  FROM DATA_GOVERNANCE.QUALITY_MONITOR_ITEM GROUP BY SOURCE_TYPE;

PROMPT
PROMPT === 检查范围预览（引擎口径：启用条目覆盖的表数）===
SELECT COUNT(*) AS COVERED_TABLES FROM (
  SELECT DISTINCT TABLESPACE_NAME, TABLE_NAME FROM DATA_GOVERNANCE.QUALITY_MONITOR_ITEM
   WHERE STATUS='ENABLED' AND TABLESPACE_NAME IS NOT NULL AND TABLE_NAME IS NOT NULL);

PROMPT
PROMPT === 表级条目按孤表类型分布（期望 BOTH 607 / NO_CONFIG 2）===
SELECT NVL(ORPHAN_TYPE,'(null)') AS ORPHAN_TYPE, COUNT(*) AS CNT
  FROM DATA_GOVERNANCE.QUALITY_MONITOR_ITEM
 WHERE SOURCE_TYPE='ORPHAN_TABLE'
 GROUP BY ORPHAN_TYPE ORDER BY 2 DESC;

PROMPT
PROMPT === ITEM_CODE 全局唯一性（TOTAL 必须等于 DISTINCT_CODE）===
SELECT COUNT(*) AS TOTAL, COUNT(DISTINCT ITEM_CODE) AS DISTINCT_CODE
  FROM DATA_GOVERNANCE.QUALITY_MONITOR_ITEM;

PROMPT
PROMPT === 依据一致性自检：条目声明的每个 CHECK_ITEMS 都必须有对应检查规则 ===
PROMPT === （引擎 dispatchRuleCheck 对未知规则类型是静默 return null，本条不查就会无声漏检）===
COL RULE_TYPE_IN_ITEM FOR A28
WITH tokens AS (
  SELECT TRIM(REGEXP_SUBSTR(m.CHECK_ITEMS, '[^,]+', 1, n.lv)) AS RT
    FROM DATA_GOVERNANCE.QUALITY_MONITOR_ITEM m
    CROSS JOIN (SELECT LEVEL AS lv FROM DUAL CONNECT BY LEVEL <= 20) n
   WHERE m.CHECK_ITEMS IS NOT NULL
     AND n.lv <= REGEXP_COUNT(m.CHECK_ITEMS, ',') + 1)
SELECT t.RT AS RULE_TYPE_IN_ITEM,
       COUNT(*) AS ITEM_CNT,
       (SELECT COUNT(*) FROM DATA_GOVERNANCE.QUALITY_CHECK_RULE r
         WHERE r.RULE_TYPE = t.RT AND r.ENABLED = 1) AS RULE_DEFINED
  FROM tokens t GROUP BY t.RT ORDER BY 1;

PROMPT
PROMPT === 排除规则效果对账（REMAIN 应等于上面的表级条目数 609）===
WITH cfg AS (
  SELECT DISTINCT T FROM (
    SELECT CHILD_TABLE AS T FROM DATA_GOVERNANCE.TABLE_RELATION_CONFIG WHERE STATUS='APPROVED'
    UNION SELECT PARENT_TABLE AS T FROM DATA_GOVERNANCE.TABLE_RELATION_CONFIG WHERE STATUS='APPROVED')
), fk AS (
  SELECT DISTINCT TABLE_NAME AS T FROM ALL_CONSTRAINTS WHERE CONSTRAINT_TYPE='R'
  UNION
  SELECT DISTINCT c.TABLE_NAME FROM ALL_CONSTRAINTS r
    JOIN ALL_CONSTRAINTS c ON c.CONSTRAINT_NAME=r.R_CONSTRAINT_NAME AND c.OWNER=r.OWNER
   WHERE r.CONSTRAINT_TYPE='R')
, base AS (
  SELECT t.OWNER, t.TABLE_NAME,
    CASE
      WHEN EXISTS (SELECT 1 FROM cfg WHERE cfg.T=t.TABLE_NAME) THEN
           CASE WHEN EXISTS (SELECT 1 FROM fk WHERE fk.T=t.TABLE_NAME) THEN 'NONE' ELSE 'NO_FK' END
      ELSE CASE WHEN EXISTS (SELECT 1 FROM fk WHERE fk.T=t.TABLE_NAME) THEN 'NO_CONFIG' ELSE 'BOTH' END
    END AS OT,
    CASE WHEN NOT EXISTS (SELECT 1 FROM QUALITY_EXCLUDE_RULE r
                           WHERE r.MATCH_TYPE='NAME_REGEX' AND r.ENABLED=1
                             AND REGEXP_LIKE(t.TABLE_NAME, r.PATTERN, 'i'))
         THEN 1 ELSE 0 END AS KEPT
    FROM ALL_TABLES t
   WHERE t.OWNER IN (SELECT SCOPE_NAME FROM QUALITY_MONITOR_SCOPE
                      WHERE SCOPE_TYPE='SCHEMA' AND ENABLED=1)
     AND t.TEMPORARY='N' AND t.TABLE_NAME NOT LIKE 'BIN$%')
SELECT COUNT(*) AS SCOPE_ALL,
       SUM(CASE WHEN KEPT=1 THEN 1 ELSE 0 END) AS AFTER_EXCLUDE,
       SUM(CASE WHEN OT <> 'NONE' THEN 1 ELSE 0 END) AS ORPHAN_BEFORE,
       SUM(CASE WHEN OT <> 'NONE' AND KEPT=1 THEN 1 ELSE 0 END) AS REMAIN
  FROM base;

EXIT
