-- ============================================================
--  CPS_FORM Oracle XE 空库初始化 · 第 7 步：补建漏建表 GOVERNANCE_CALENDAR（幂等）
--
--  执行时机：紧随 51-post-restore-quality-seed.sql（entrypoint 按文件名字典序执行）。
--  执行身份：sqlplus / as sysdba（本文件 ALTER SESSION 切到 XEPDB1 + DATA_GOVERNANCE）。
--
--  ★ 为什么需要这一步（2026-09-20 实测）：
--    治理日历（V3.9.7 新增）的数据表 GOVERNANCE_CALENDAR 与序列 SEQ_GOVERNANCE_CALENDAR
--    在整库（含所有 schema）都不存在，导致 GovernanceCalendarService 每次同步治理事件都失败：
--        WARN GovernanceCalendarService : 同步治理事件失败（表 GOVERNANCE_CALENDAR 可能不存在）:
--        ORA-00942: table or view does not exist
--        [SELECT COUNT(*) FROM GOVERNANCE_CALENDAR WHERE SOURCE_MODULE = ? AND SOURCE_ID = ?]
--    该告警在每次「执行检查」时都会出现（检查任务会同步一条治理事件）。
--
--  ★ 根因（同类问题一整批，非孤例）：
--    当年治理库是按「实体类 + MyBatis Mapper XML」逆向重建的，
--    **而绕过 Mapper、用 jdbcTemplate 拼裸 SQL 访问的表没有实体类、没有 Mapper，整批被漏掉**。
--    本脚本只补其中证据最充分的一张：GOVERNANCE_CALENDAR 的 INSERT 列表与 SELECT 列表
--    都是完整的 13 列且两侧一致，可直接照抄，无需猜测。
--    其余 11 张同类漏表（CHANGE_NOTIFICATION / DATA_ACCESS_AUDIT_LOG / DATA_SECURITY_RISK /
--    INSPECTION_REPORT / DATA_PROFILE_RESULT / QUERY_HISTORY / SYSTEM_CONFIG / SYSTEM_ENTRY /
--    SYSTEM_SCHEDULE / GOVERNANCE_WEIGHT_CONFIG / APICONFIG）**尚未补建** ——
--    它们在代码里只暴露了被引用的少数几列，照此建表属于猜测，需逐张按其 INSERT 语句核准后再补。
--
--  ★ 列清单出处（GovernanceCalendarService.java，逐字对照，13 列）：
--    读：SELECT ID, TITLE, DESCRIPTION, EVENT_TYPE, TO_CHAR(START_TIME), TO_CHAR(END_TIME),
--               OWNER, STATUS, RELATED_TABLE, SOURCE_MODULE, SOURCE_ID,
--               TO_CHAR(CREATE_TIME), TO_CHAR(UPDATE_TIME) FROM GOVERNANCE_CALENDAR
--    写：INSERT INTO GOVERNANCE_CALENDAR (ID, TITLE, DESCRIPTION, EVENT_TYPE,
--               START_TIME, END_TIME, OWNER, STATUS, RELATED_TABLE,
--               SOURCE_MODULE, SOURCE_ID, CREATE_TIME, UPDATE_TIME)
--         VALUES (SEQ_GOVERNANCE_CALENDAR.NEXTVAL, ?, ?, ?,
--                 TO_DATE(?,'YYYY-MM-DD HH24:MI:SS'), TO_DATE(?,'YYYY-MM-DD HH24:MI:SS'),
--                 ?, ?, ?, ?, ?, SYSDATE, SYSDATE)
--
--  ★ 列名一律加双引号：与库内其它逆向生成的表保持同一风格，规避保留字风险
--    （Oracle 未加引号的标识符会折叠为大写，与带引号的大写名等价，故代码里的裸列名照样能解析）。
--
--  幂等保证：表已存在则整段跳过，可安全重复执行。
-- ============================================================

ALTER SESSION SET CONTAINER = XEPDB1;
ALTER SESSION SET CURRENT_SCHEMA = DATA_GOVERNANCE;

SET DEFINE OFF
SET SERVEROUTPUT ON SIZE UNLIMITED
SET FEEDBACK OFF
SET PAGESIZE 200
SET LINESIZE 200

DECLARE
  v_tbl NUMBER;
  v_seq NUMBER;
BEGIN
  SELECT COUNT(*) INTO v_tbl FROM ALL_TABLES
   WHERE OWNER = 'DATA_GOVERNANCE' AND TABLE_NAME = 'GOVERNANCE_CALENDAR';

  IF v_tbl = 0 THEN
    EXECUTE IMMEDIATE '
      CREATE TABLE "GOVERNANCE_CALENDAR" (
        "ID"            NUMBER(19)      NOT NULL,
        "TITLE"         VARCHAR2(500),
        "DESCRIPTION"   VARCHAR2(2000),
        "EVENT_TYPE"    VARCHAR2(50),
        "START_TIME"    DATE,
        "END_TIME"      DATE,
        "OWNER"         VARCHAR2(100),
        "STATUS"        VARCHAR2(30),
        "RELATED_TABLE" VARCHAR2(200),
        "SOURCE_MODULE" VARCHAR2(50),
        "SOURCE_ID"     NUMBER(19),
        "CREATE_TIME"   DATE,
        "UPDATE_TIME"   DATE,
        CONSTRAINT "PK_GOVERNANCE_CALENDAR" PRIMARY KEY ("ID")
      )';
    EXECUTE IMMEDIATE 'COMMENT ON TABLE "GOVERNANCE_CALENDAR" IS ''治理日历事件（V3.9.7）—— 检查任务/整改等治理动作同步生成的日历事件''';
    EXECUTE IMMEDIATE 'COMMENT ON COLUMN "GOVERNANCE_CALENDAR"."SOURCE_MODULE" IS ''来源模块，配合 SOURCE_ID 做去重（同来源同 ID 则 UPDATE）''';
    DBMS_OUTPUT.PUT_LINE('CPS-INIT[calendar]: 已补建表 GOVERNANCE_CALENDAR（13 列 + 主键）');
  ELSE
    DBMS_OUTPUT.PUT_LINE('CPS-INIT[calendar]: 表 GOVERNANCE_CALENDAR 已存在，跳过（幂等）');
  END IF;

  SELECT COUNT(*) INTO v_seq FROM ALL_SEQUENCES
   WHERE SEQUENCE_OWNER = 'DATA_GOVERNANCE' AND SEQUENCE_NAME = 'SEQ_GOVERNANCE_CALENDAR';
  IF v_seq = 0 THEN
    EXECUTE IMMEDIATE 'CREATE SEQUENCE "SEQ_GOVERNANCE_CALENDAR" START WITH 1 INCREMENT BY 1 NOCACHE';
    DBMS_OUTPUT.PUT_LINE('CPS-INIT[calendar]: 已补建序列 SEQ_GOVERNANCE_CALENDAR');
  ELSE
    DBMS_OUTPUT.PUT_LINE('CPS-INIT[calendar]: 序列 SEQ_GOVERNANCE_CALENDAR 已存在，跳过（幂等）');
  END IF;
EXCEPTION
  WHEN OTHERS THEN
    DBMS_OUTPUT.PUT_LINE('CPS-INIT[calendar]: 补建失败 -> ' || SQLERRM);
    RAISE;
END;
/

COMMIT;

PROMPT === 治理日历自检（表 1 / 序列 1 / 列数 13）===
SELECT (SELECT COUNT(*) FROM ALL_TABLES
         WHERE OWNER='DATA_GOVERNANCE' AND TABLE_NAME='GOVERNANCE_CALENDAR') AS TBL,
       (SELECT COUNT(*) FROM ALL_SEQUENCES
         WHERE SEQUENCE_OWNER='DATA_GOVERNANCE' AND SEQUENCE_NAME='SEQ_GOVERNANCE_CALENDAR') AS SEQ,
       (SELECT COUNT(*) FROM ALL_TAB_COLUMNS
         WHERE OWNER='DATA_GOVERNANCE' AND TABLE_NAME='GOVERNANCE_CALENDAR') AS COLS
  FROM DUAL;

PROMPT === 列清单 ===
SELECT COLUMN_NAME, DATA_TYPE, DATA_LENGTH, NULLABLE
  FROM ALL_TAB_COLUMNS
 WHERE OWNER='DATA_GOVERNANCE' AND TABLE_NAME='GOVERNANCE_CALENDAR'
 ORDER BY COLUMN_ID;

EXIT
