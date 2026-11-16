-- ============================================================================
--  V5.8_001_unified_standard_binding.sql
--  统一「标准锚点」绑定模型（M1）
--
--  背景（2026-11-09 实测 LCQD schema）：
--    DG_DATA_STANDARD_BINDING   43 行  标准条目 → 表.字段（ITEM_ID 强引用）
--    DG_DATA_ELEMENT_MAPPING    22 行  数据元   → 表.字段（ELEMENT_CODE 弱引用）
--    DG_REFERENCE_MAPPING        5 行  源系统代码 ↔ 目标系统代码（跨系统编码映射，与字段绑定无关）
--    DG_BUSINESS_TERM          术语主表（存在）；术语-字段映射表不存在
--
--    → 真正重复的只有前两张（都是「某个标准资产 → 表字段」），
--      统一到一张表后用 BIND_TYPE 区分锚点类型，避免两套 CRUD 与两处落标检查。
--    → DG_REFERENCE_MAPPING 语义不同，保持独立，不做合并。
--
--  ★ 结构：本脚本刻意拆成「两个匿名块」
--      块 1：只做 ALTER TABLE ADD COLUMN（全部 EXECUTE IMMEDIATE 动态执行）
--      块 2：DML 迁移（此时列已存在，静态 SQL 可正常编译）
--    原因：PL/SQL 在**编译期**校验列名，若在同一块里先加列再用静态 SQL 引用新列，
--          会直接 ORA-00904 编译失败（首版即因此失败）。
--
--  执行环境：docker 容器 oracletrae / PDB=XEPDB1 / schema=LCQD
--    docker cp V5.8_001_unified_standard_binding.sql oracletrae:/tmp/v58.sql
--    docker exec oracletrae bash -lc "sqlplus -s system/oracle@//localhost:1521/XEPDB1 @/tmp/v58.sql"
--
--  幂等：加列前查 ALL_TAB_COLUMNS；迁移前先删 BIND_TYPE='DATA_ELEMENT'；索引捕获 -955
--  回滚：见文件末尾
-- ============================================================================

SET DEFINE OFF
SET SERVEROUTPUT ON
SET PAGESIZE 200
SET LINESIZE 200

ALTER SESSION SET CURRENT_SCHEMA = LCQD;

-- ===========================================================================
--  块 1：扩展表结构
-- ===========================================================================
DECLARE
  v_sql VARCHAR2(400);

  PROCEDURE add_col(p_col VARCHAR2, p_type VARCHAR2) IS
    n NUMBER;
  BEGIN
    SELECT COUNT(*) INTO n FROM ALL_TAB_COLUMNS
     WHERE OWNER = 'LCQD' AND TABLE_NAME = 'DG_DATA_STANDARD_BINDING' AND COLUMN_NAME = p_col;
    IF n = 0 THEN
      v_sql := 'ALTER TABLE DG_DATA_STANDARD_BINDING ADD (' || p_col || ' ' || p_type || ')';
      EXECUTE IMMEDIATE v_sql;
      DBMS_OUTPUT.PUT_LINE('  + 新增列 ' || p_col);
    ELSE
      DBMS_OUTPUT.PUT_LINE('  = 列已存在 ' || p_col);
    END IF;
  END;
BEGIN
  DBMS_OUTPUT.PUT_LINE('===== 1) 扩展统一绑定表结构 =====');
  add_col('BIND_TYPE',    'VARCHAR2(32) DEFAULT ''STANDARD''');
  add_col('BIND_ITEM_ID', 'NUMBER');
  add_col('FIELD_TYPE',   'VARCHAR2(64)');
  add_col('FIELD_LENGTH', 'NUMBER');

  -- 索引（幂等：-955 = 已存在）
  BEGIN
    EXECUTE IMMEDIATE 'CREATE INDEX IDX_DGSB_ANCHOR ON DG_DATA_STANDARD_BINDING (BIND_TYPE, BIND_ITEM_ID)';
    DBMS_OUTPUT.PUT_LINE('  + 索引 IDX_DGSB_ANCHOR');
  EXCEPTION WHEN OTHERS THEN
    IF SQLCODE = -955 THEN DBMS_OUTPUT.PUT_LINE('  = 索引已存在 IDX_DGSB_ANCHOR');
    ELSE RAISE; END IF;
  END;

  BEGIN
    EXECUTE IMMEDIATE 'CREATE INDEX IDX_DGSB_FIELD ON DG_DATA_STANDARD_BINDING (TABLE_NAME, COLUMN_NAME)';
    DBMS_OUTPUT.PUT_LINE('  + 索引 IDX_DGSB_FIELD');
  EXCEPTION WHEN OTHERS THEN
    IF SQLCODE = -955 THEN DBMS_OUTPUT.PUT_LINE('  = 索引已存在 IDX_DGSB_FIELD');
    ELSE RAISE; END IF;
  END;

  COMMIT;
END;
/

-- ===========================================================================
--  块 2：数据回填与迁移（列已在块 1 建好）
-- ===========================================================================
DECLARE
  v_cnt NUMBER;
  v_orphan NUMBER;
BEGIN
  DBMS_OUTPUT.PUT_LINE('===== 2) 回填 STANDARD =====');
  UPDATE DG_DATA_STANDARD_BINDING
     SET BIND_TYPE = 'STANDARD',
         BIND_ITEM_ID = ITEM_ID
   WHERE BIND_TYPE IS NULL OR BIND_ITEM_ID IS NULL;
  DBMS_OUTPUT.PUT_LINE('  回填 ' || SQL%ROWCOUNT || ' 行');

  DBMS_OUTPUT.PUT_LINE('===== 3) 迁移数据元映射 =====');
  DELETE FROM DG_DATA_STANDARD_BINDING WHERE BIND_TYPE = 'DATA_ELEMENT';
  DELETE FROM DG_DATA_STANDARD_BINDING WHERE BIND_TYPE = 'TERM';
  DBMS_OUTPUT.PUT_LINE('  清理历史迁移行完成');

  INSERT INTO DG_DATA_STANDARD_BINDING (
    ID, BIND_TYPE, BIND_ITEM_ID, ITEM_ID,
    TABLESPACE_NAME, TABLE_NAME, COLUMN_NAME,
    FIELD_TYPE, FIELD_LENGTH,
    IS_COMPLIANT, CHECK_RESULT,
    CREATE_TIME, UPDATE_TIME, CREATE_BY, UPDATE_BY
  )
  SELECT (SELECT NVL(MAX(ID), 0) FROM DG_DATA_STANDARD_BINDING) + ROWNUM,
         'DATA_ELEMENT',
         e.ID,
         NULL,
         m.TABLESPACE_NAME, m.TABLE_NAME, m.COLUMN_NAME,
         m.FIELD_TYPE, m.FIELD_LENGTH,
         CASE WHEN m.COMPLIANCE_STATUS = 'COMPLIANT' THEN 1
              WHEN m.COMPLIANCE_STATUS = 'NON_COMPLIANT' THEN 0
              ELSE NULL END,
         m.COMPLIANCE_DETAIL,
         NVL(m.CREATE_TIME, SYSDATE), NVL(m.UPDATE_TIME, SYSDATE),
         m.CREATE_BY, m.UPDATE_BY
    -- 源表 DG_DATA_ELEMENT_MAPPING 存在同锚点+同字段的重复登记（实测 3 组），
    -- 迁移时按 (ELEMENT_CODE, TABLE_NAME, COLUMN_NAME) 去重，只保留最早一条。
    FROM (
      SELECT t.*,
             ROW_NUMBER() OVER (
               PARTITION BY t.ELEMENT_CODE, t.TABLE_NAME, t.COLUMN_NAME
               ORDER BY t.ID
             ) AS RN
        FROM DG_DATA_ELEMENT_MAPPING t
       WHERE t.TABLE_NAME IS NOT NULL
    ) m
    LEFT JOIN DG_DATA_ELEMENT e ON e.ELEMENT_CODE = m.ELEMENT_CODE
   WHERE m.RN = 1;
  DBMS_OUTPUT.PUT_LINE('  迁移 ' || SQL%ROWCOUNT || ' 行');

  SELECT COUNT(*) INTO v_orphan
    FROM DG_DATA_STANDARD_BINDING
   WHERE BIND_TYPE = 'DATA_ELEMENT' AND BIND_ITEM_ID IS NULL;
  IF v_orphan > 0 THEN
    DBMS_OUTPUT.PUT_LINE('  ⚠ 有 ' || v_orphan || ' 行未匹配到 DG_DATA_ELEMENT（ELEMENT_CODE 对不上），BIND_ITEM_ID 为空，需人工核对');
  END IF;

  COMMIT;
  DBMS_OUTPUT.PUT_LINE('===== M1 结构改造与迁移完成 =====');
EXCEPTION
  WHEN OTHERS THEN
    ROLLBACK;
    DBMS_OUTPUT.PUT_LINE('失败: ' || SQLERRM);
    RAISE;
END;
/

PROMPT
PROMPT ============================================================
PROMPT  自检 1：按 BIND_TYPE 统计（期望 STANDARD=43 / DATA_ELEMENT=22）
PROMPT ============================================================
SELECT BIND_TYPE, COUNT(*) AS CNT, COUNT(BIND_ITEM_ID) AS WITH_ANCHOR
  FROM DG_DATA_STANDARD_BINDING
 GROUP BY BIND_TYPE
 ORDER BY BIND_TYPE;

PROMPT
PROMPT 自检 2：迁移后锚点缺失明细（期望 0 行）
PROMPT
SELECT ID, TABLE_NAME, COLUMN_NAME
  FROM DG_DATA_STANDARD_BINDING
 WHERE BIND_TYPE = 'DATA_ELEMENT' AND BIND_ITEM_ID IS NULL
 FETCH FIRST 10 ROWS ONLY;

PROMPT
PROMPT 自检 3：同一字段被多类锚点命中的样例（验证统一表的价值）
PROMPT
SELECT TABLE_NAME, COLUMN_NAME, COUNT(*) AS ANCHOR_CNT,
       LISTAGG(BIND_TYPE, ',') WITHIN GROUP (ORDER BY BIND_TYPE) AS TYPES
  FROM DG_DATA_STANDARD_BINDING
 WHERE BIND_ITEM_ID IS NOT NULL
 GROUP BY TABLE_NAME, COLUMN_NAME
HAVING COUNT(*) > 1
 ORDER BY COUNT(*) DESC
 FETCH FIRST 10 ROWS ONLY;

PROMPT
PROMPT ============================================================
PROMPT  回滚（手工执行）：
PROMPT    DELETE FROM DG_DATA_STANDARD_BINDING WHERE BIND_TYPE <> 'STANDARD';
PROMPT    UPDATE DG_DATA_STANDARD_BINDING SET BIND_TYPE='STANDARD';
PROMPT    ALTER TABLE DG_DATA_STANDARD_BINDING DROP COLUMN BIND_TYPE;
PROMPT    ALTER TABLE DG_DATA_STANDARD_BINDING DROP COLUMN BIND_ITEM_ID;
PROMPT    ALTER TABLE DG_DATA_STANDARD_BINDING DROP COLUMN FIELD_TYPE;
PROMPT    ALTER TABLE DG_DATA_STANDARD_BINDING DROP COLUMN FIELD_LENGTH;
PROMPT    DROP INDEX IDX_DGSB_ANCHOR;  DROP INDEX IDX_DGSB_FIELD;
PROMPT  数据还原（备份表）：
PROMPT    INSERT INTO DG_DATA_STANDARD_BINDING (ID,ITEM_ID,TABLESPACE_NAME,TABLE_NAME,COLUMN_NAME,
PROMPT      BIND_REASON,IS_COMPLIANT,CHECK_RESULT,CHECK_TIME,CREATE_TIME,UPDATE_TIME,CREATE_BY,UPDATE_BY)
PROMPT      SELECT ID,ITEM_ID,TABLESPACE_NAME,TABLE_NAME,COLUMN_NAME,
PROMPT      BIND_REASON,IS_COMPLIANT,CHECK_RESULT,CHECK_TIME,CREATE_TIME,UPDATE_TIME,CREATE_BY,UPDATE_BY
PROMPT      FROM DG_DATA_STANDARD_BINDING_BAK1109;
PROMPT ============================================================
