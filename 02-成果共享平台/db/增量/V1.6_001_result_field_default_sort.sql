-- ============================================================================
--  V1.6_001_result_field_default_sort.sql
--  成果信息共享查询平台 · 字段配置「默认排序」增量脚本
--
--  前置：已执行 V1.0_001_result_share_core.sql（RS_FIELD_DEF 已存在）
--  执行身份：以 **LCQD 用户**直连目标库执行（与平台 @DS("lcqd") 同一 schema）
--      sqlplus -S "LCQD/******@//host:1521/服务名" @V1.6_001_result_field_default_sort.sql
--
--  内容：
--    PART 1  RS_FIELD_DEF 加列 2 个 + 检查约束 + 列注释
--    PART 2  自检
--
--  设计口径：
--    IS_DEFAULT_SORT  = '1' 时，该字段参与成果列表的默认排序
--                       仅 DATE / DATETIME / SELECT 三种类型允许开启（后端保存时归一化）
--    DEFAULT_SORT_DIR = 'ASC' 正序 / 'DESC' 倒序
--    排序优先级        ：日期/日期时间 > 下拉单选；同类型多个字段按 SORT_NO 先后
--
--  幂等：加列先查 ALL_TAB_COLUMNS、约束先查 USER_CONSTRAINTS；
--        重复执行不报错、不重复建。DDL 自带提交，末尾补 COMMIT 覆盖 UPDATE。
-- ============================================================================

SET DEFINE OFF
SET SERVEROUTPUT ON SIZE UNLIMITED
SET PAGESIZE 200
SET LINESIZE 300

DECLARE
  -- 加列：先查数据字典，已存在则跳过
  PROCEDURE add_col(p_tab VARCHAR2, p_col VARCHAR2, p_type VARCHAR2) IS
    v_cnt NUMBER;
  BEGIN
    SELECT COUNT(*) INTO v_cnt
      FROM USER_TAB_COLUMNS
     WHERE TABLE_NAME  = UPPER(p_tab)
       AND COLUMN_NAME = UPPER(p_col);
    IF v_cnt = 0 THEN
      EXECUTE IMMEDIATE 'ALTER TABLE '||p_tab||' ADD ('||p_col||' '||p_type||')';
      DBMS_OUTPUT.PUT_LINE('CPS-INIT[rs-default-sort]: 已加列 '||p_tab||'.'||p_col);
    ELSE
      DBMS_OUTPUT.PUT_LINE('CPS-INIT[rs-default-sort]: 列已存在，跳过 '||p_tab||'.'||p_col);
    END IF;
  END;

  -- 加约束：已存在则跳过（避免 ORA-02264）
  PROCEDURE add_check(p_tab VARCHAR2, p_name VARCHAR2, p_expr VARCHAR2) IS
    v_cnt NUMBER;
  BEGIN
    SELECT COUNT(*) INTO v_cnt
      FROM USER_CONSTRAINTS
     WHERE TABLE_NAME      = UPPER(p_tab)
       AND CONSTRAINT_NAME = UPPER(p_name);
    IF v_cnt = 0 THEN
      EXECUTE IMMEDIATE 'ALTER TABLE '||p_tab||' ADD CONSTRAINT '||p_name||' CHECK ('||p_expr||')';
      DBMS_OUTPUT.PUT_LINE('CPS-INIT[rs-default-sort]: 已加约束 '||p_name);
    ELSE
      DBMS_OUTPUT.PUT_LINE('CPS-INIT[rs-default-sort]: 约束已存在，跳过 '||p_name);
    END IF;
  END;
BEGIN
  --------------------------------------------------------------------------
  -- PART 1：RS_FIELD_DEF 加列 + 约束 + 注释
  --------------------------------------------------------------------------
  add_col('RS_FIELD_DEF', 'IS_DEFAULT_SORT',  'CHAR(1) DEFAULT ''0''');
  add_col('RS_FIELD_DEF', 'DEFAULT_SORT_DIR', 'VARCHAR2(4) DEFAULT ''ASC''');

  -- 存量行补默认值（DEFAULT 只对新行生效的旧库也能兜住）
  -- ★ 必须用动态 SQL：静态 SQL 在块编译期就要解析新列，会报 ORA-00904
  EXECUTE IMMEDIATE 'UPDATE RS_FIELD_DEF SET IS_DEFAULT_SORT = ''0'' WHERE IS_DEFAULT_SORT IS NULL';
  EXECUTE IMMEDIATE 'UPDATE RS_FIELD_DEF SET DEFAULT_SORT_DIR = ''ASC'' WHERE DEFAULT_SORT_DIR IS NULL';

  add_check('RS_FIELD_DEF', 'CK_RS_FD_DEFAULT_SORT',
            'IS_DEFAULT_SORT IN (''0'',''1'') AND DEFAULT_SORT_DIR IN (''ASC'',''DESC'')');

  EXECUTE IMMEDIATE q'[COMMENT ON COLUMN RS_FIELD_DEF.IS_DEFAULT_SORT IS '是否作为成果列表默认排序字段（1/0）；仅日期/日期时间/下拉单选可开启']';
  EXECUTE IMMEDIATE q'[COMMENT ON COLUMN RS_FIELD_DEF.DEFAULT_SORT_DIR IS '默认排序方向：ASC 正序 / DESC 倒序']';
END;
/

COMMIT;

PROMPT
PROMPT ============================================================
PROMPT  自检：期望 2 行（IS_DEFAULT_SORT / DEFAULT_SORT_DIR）
PROMPT ============================================================
SELECT COLUMN_NAME, DATA_TYPE, DATA_LENGTH, DATA_DEFAULT
  FROM USER_TAB_COLUMNS
 WHERE TABLE_NAME = 'RS_FIELD_DEF'
   AND COLUMN_NAME IN ('IS_DEFAULT_SORT','DEFAULT_SORT_DIR')
 ORDER BY COLUMN_NAME;

PROMPT
PROMPT ============================================================
PROMPT  自检：约束（期望 1 行）
PROMPT ============================================================
SELECT CONSTRAINT_NAME, CONSTRAINT_TYPE, STATUS
  FROM USER_CONSTRAINTS
 WHERE TABLE_NAME = 'RS_FIELD_DEF'
   AND CONSTRAINT_NAME = 'CK_RS_FD_DEFAULT_SORT';

PROMPT
PROMPT ============================================================
PROMPT  自检：已开启默认排序的字段（初始应为 0 行，配置后逐条出现）
PROMPT ============================================================
SELECT FIELD_NAME, FIELD_TYPE, DEFAULT_SORT_DIR
  FROM RS_FIELD_DEF
 WHERE IS_DEFAULT_SORT = '1'
 ORDER BY SORT_NO, ID;

EXIT
