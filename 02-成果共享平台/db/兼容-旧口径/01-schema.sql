-- ============================================================================
--  01-schema.sql
--  成果信息共享查询平台 · 第 1 步：表空间 + schema 用户 RESULT_SHARE + 权限
--
--  依据：02-架构设计.md §3.3.4（新建独立 schema RESULT_SHARE）+ §14.2 A3/A4
--
--  执行身份：**必须以 sysdba 执行**（建表空间 / 建用户 / 授权需要 SYSDBA）
--  执行方式：
--      docker cp 01-schema.sql oracletrae:/tmp/01.sql
--      docker exec -e NLS_LANG=AMERICAN_AMERICA.AL32UTF8 oracletrae \
--             sqlplus -S "/ as sysdba" "@/tmp/01.sql"
--
--  幂等：全部对象用 PL/SQL 匿名块守卫；重复执行输出「已存在，跳过」，不报错。
--  ★ SQL*Plus 陷阱：顶部必须 SET DEFINE OFF（URL/数据中的 & 会被当替换变量）
--  ★ PROMPT 行尾不能写 '-'（会被当续行符吞掉下一行）
-- ============================================================================

SET DEFINE OFF
SET SERVEROUTPUT ON SIZE UNLIMITED
SET PAGESIZE 500
SET LINESIZE 300

-- 进入 PDB（sysdba 从 CDB 根连入时必需）
ALTER SESSION SET CONTAINER = XEPDB1;

-- ---------------------------------------------------------------------------
-- 1) 表空间 RESULT_SHARE（独立于 dg 的 DATA_GOV，便于配额与备份）
-- ---------------------------------------------------------------------------
DECLARE
  v_cnt NUMBER;
BEGIN
  SELECT COUNT(*) INTO v_cnt FROM DBA_TABLESPACES WHERE TABLESPACE_NAME = 'RESULT_SHARE';
  IF v_cnt = 0 THEN
    EXECUTE IMMEDIATE
      'CREATE TABLESPACE RESULT_SHARE DATAFILE ''/opt/oracle/oradata/XE/XEPDB1/result_share01.dbf'''
      || ' SIZE 200M AUTOEXTEND ON NEXT 50M MAXSIZE 2048M'
      || ' EXTENT MANAGEMENT LOCAL SEGMENT SPACE MANAGEMENT AUTO';
    DBMS_OUTPUT.PUT_LINE('CPS-INIT[rs-schema]: 表空间 RESULT_SHARE 已创建');
  ELSE
    DBMS_OUTPUT.PUT_LINE('CPS-INIT[rs-schema]: 表空间 RESULT_SHARE 已存在，跳过（幂等）');
  END IF;
END;
/

-- ---------------------------------------------------------------------------
-- 2) schema 用户 RESULT_SHARE（密码同名，与 dg 的 DATA_GOVERNANCE 风格一致）
-- ---------------------------------------------------------------------------
DECLARE
  v_cnt NUMBER;
BEGIN
  SELECT COUNT(*) INTO v_cnt FROM DBA_USERS WHERE USERNAME = 'RESULT_SHARE';
  IF v_cnt = 0 THEN
    EXECUTE IMMEDIATE
      'CREATE USER RESULT_SHARE IDENTIFIED BY RESULT_SHARE'
      || ' DEFAULT TABLESPACE RESULT_SHARE QUOTA UNLIMITED ON RESULT_SHARE';
    DBMS_OUTPUT.PUT_LINE('CPS-INIT[rs-schema]: 用户 RESULT_SHARE 已创建');
  ELSE
    DBMS_OUTPUT.PUT_LINE('CPS-INIT[rs-schema]: 用户 RESULT_SHARE 已存在，跳过（幂等）');
  END IF;
END;
/

-- ---------------------------------------------------------------------------
-- 3) 权限（一次授全；GRANT 天然幂等，重复执行不报错）
--    ★ CREATE ANY INDEX 是最易漏的一条：内联 PRIMARY KEY / UNIQUE
--      会隐式建唯一索引，只授 CREATE TABLE 时「单建表能过、带主键就挂」。
-- ---------------------------------------------------------------------------
GRANT CONNECT, RESOURCE TO RESULT_SHARE;
GRANT CREATE SESSION, CREATE TABLE, CREATE VIEW, CREATE SEQUENCE, CREATE PROCEDURE,
      CREATE SYNONYM, CREATE TRIGGER, CREATE TYPE TO RESULT_SHARE;

-- 与 dg 对齐的宽度权限
GRANT SELECT ANY TABLE TO RESULT_SHARE;
GRANT CREATE ANY TABLE, CREATE ANY INDEX, DROP ANY TABLE, ALTER ANY TABLE,
      COMMENT ANY TABLE TO RESULT_SHARE;

-- 表空间配额（UNLIMITED TABLESPACE 为系统权限；CREATE TABLESPACE 由执行本脚本的
-- sysdba 持有，不授予业务 schema —— 见 README「与要求的差异及理由」）
GRANT UNLIMITED TABLESPACE TO RESULT_SHARE;
ALTER USER RESULT_SHARE QUOTA UNLIMITED ON RESULT_SHARE;

COMMIT;

-- ---------------------------------------------------------------------------
-- 自检
-- ---------------------------------------------------------------------------
PROMPT
PROMPT ============================================================
PROMPT  自检1：schema 用户 RESULT_SHARE（期望 1 行，状态 OPEN）
PROMPT ============================================================
SELECT USERNAME, DEFAULT_TABLESPACE, ACCOUNT_STATUS
  FROM DBA_USERS WHERE USERNAME = 'RESULT_SHARE';

PROMPT
PROMPT ============================================================
PROMPT  自检2：表空间 RESULT_SHARE（期望 1 行，ONLINE，200M）
PROMPT ============================================================
SELECT TABLESPACE_NAME, STATUS, BLOCK_SIZE
  FROM DBA_TABLESPACES WHERE TABLESPACE_NAME = 'RESULT_SHARE';
SELECT FILE_NAME, ROUND(BYTES/1048576) AS SIZE_MB, AUTOEXTENSIBLE
  FROM DBA_DATA_FILES WHERE TABLESPACE_NAME = 'RESULT_SHARE';

PROMPT
PROMPT ============================================================
PROMPT  自检3：RESULT_SHARE 被授予的系统权限（期望 >= 11 条）
PROMPT ============================================================
SELECT PRIVILEGE FROM DBA_SYS_PRIVS WHERE GRANTEE = 'RESULT_SHARE' ORDER BY PRIVILEGE;

EXIT
