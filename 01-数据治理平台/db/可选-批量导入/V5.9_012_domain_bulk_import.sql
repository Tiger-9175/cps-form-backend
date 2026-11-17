-- ============================================================================
--  V5.9_012_domain_bulk_import.sql
--  数据架构（DG_BUSINESS_DOMAIN）批量导入模板
--
--  ★ 用途：一次性维护整棵数据架构树（几十~几百个节点），无需在页面上逐个点。
--
--  ★ 使用方法
--    1. 在「块 3」的 INSERT 区按模板粘贴你的数据（一行一个节点）
--    2. 整份脚本丢给 sqlplus 执行即可；建议先跑「块 4 校验」，通过后再跑「块 5 入库」
--    3. 全部幂等：重复执行不会产生重复节点（按 DOMAIN_CODE 匹配）
--
--  ★ 为什么用「父编码」而不是「父ID」
--    维护人员手上只有编码（MASTER_DATA / SUBJECT_MATERIAL …），不知道数据库自增 ID。
--    脚本分两步：先按编码 upsert 全部节点，再按父编码回填 PARENT_ID，
--    因此同一批数据里「子节点写在父节点前面」也能正确挂载。
--
--  ★ 三个前置事实（已实测，2026-11-17）
--    ① 表结构 22 列，主键 ID 走 SEQ_DG_BUSINESS_DOMAIN
--    ② 但序列 LAST_NUMBER=10，而表里最大 ID 已到 18 —— 直接用会撞主键！
--       块 2 会自动把序列推到安全位置
--    ③ NODE_TYPE / TRACK_TYPE 有 CHECK 约束，只接受下列枚举：
--         NODE_TYPE : DOMAIN / FLOW_GROUP / FLOW / SUBJECT / TOPIC / ENTITY
--         TRACK_TYPE: PROCESS / SUBJECT / UNDEFINED
--       对应 DCMM 分层：
--         L1 主题域分组      = DOMAIN
--         L2 业务域          = FLOW_GROUP   （流程化轨道）
--         L2 主题域          = SUBJECT      （非流程化轨道）
--         L3 业务过程        = FLOW         （流程化轨道，叶子，可挂表）
--         L3 业务对象        = TOPIC        （非流程化轨道）
--         L4 逻辑数据实体    = ENTITY       （非流程化轨道，叶子，可挂表）
--
--  执行环境：docker 容器 oracletrae / PDB=XEPDB1 / schema=LCQD
-- ============================================================================

SET DEFINE OFF
SET SERVEROUTPUT ON SIZE UNLIMITED
SET PAGESIZE 200
SET LINESIZE 200
SET FEEDBACK OFF

ALTER SESSION SET CURRENT_SCHEMA = LCQD;

PROMPT
PROMPT ============================================================
PROMPT  块 1：序列校正（防止主键冲突）
PROMPT ============================================================
DECLARE
  v_seq   NUMBER;
  v_max   NUMBER;
  v_diff  NUMBER;
BEGIN
  SELECT LAST_NUMBER INTO v_seq
    FROM ALL_SEQUENCES
   WHERE SEQUENCE_OWNER='LCQD' AND SEQUENCE_NAME='SEQ_DG_BUSINESS_DOMAIN';
  SELECT NVL(MAX(ID),0) INTO v_max FROM DG_BUSINESS_DOMAIN;

  IF v_seq <= v_max THEN
    v_diff := v_max - v_seq + 1;
    EXECUTE IMMEDIATE 'ALTER SEQUENCE SEQ_DG_BUSINESS_DOMAIN INCREMENT BY ' || v_diff;
    EXECUTE IMMEDIATE 'SELECT SEQ_DG_BUSINESS_DOMAIN.NEXTVAL FROM DUAL' INTO v_seq;
    EXECUTE IMMEDIATE 'ALTER SEQUENCE SEQ_DG_BUSINESS_DOMAIN INCREMENT BY 1';
    DBMS_OUTPUT.PUT_LINE('  + 序列已推进 ' || v_diff || '，下次取值 > ' || v_max);
  ELSE
    DBMS_OUTPUT.PUT_LINE('  = 序列安全（下一值 ' || v_seq || ' > 表最大 ID ' || v_max || '）');
  END IF;
END;
/

PROMPT
PROMPT ============================================================
PROMPT  块 2：准备导入临时表
PROMPT ============================================================
DECLARE
  n NUMBER;
BEGIN
  SELECT COUNT(*) INTO n FROM ALL_TABLES
   WHERE OWNER='LCQD' AND TABLE_NAME='TMP_DOMAIN_IMPORT';
  IF n = 0 THEN
    EXECUTE IMMEDIATE '
      CREATE TABLE TMP_DOMAIN_IMPORT (
        SEQ_NO       NUMBER,
        PARENT_CODE  VARCHAR2(200),
        DOMAIN_CODE  VARCHAR2(200),
        DOMAIN_NAME  VARCHAR2(500),
        NODE_TYPE    VARCHAR2(50),
        TRACK_TYPE   VARCHAR2(50)   DEFAULT ''UNDEFINED'',
        SORT_ORDER   NUMBER         DEFAULT 0,
        DESCRIPTION  VARCHAR2(2000),
        OWNER_USER   VARCHAR2(200)
      )';
    DBMS_OUTPUT.PUT_LINE('  + 已创建 TMP_DOMAIN_IMPORT');
  ELSE
    DBMS_OUTPUT.PUT_LINE('  = TMP_DOMAIN_IMPORT 已存在，将清空后重用');
  END IF;
END;
/

TRUNCATE TABLE TMP_DOMAIN_IMPORT;

-- ============================================================================
--  块 3：★ 在这里粘贴你的数据 ★
--        列顺序：父编码, 编码, 名称, 节点类型, 轨道类型, 排序, 描述, 负责人
--        父编码留空 = 根节点（L1 主题域分组）
--        示例数据仅作演示，正式使用时整段替换
-- ============================================================================
INSERT INTO TMP_DOMAIN_IMPORT (SEQ_NO, PARENT_CODE, DOMAIN_CODE, DOMAIN_NAME, NODE_TYPE, TRACK_TYPE, SORT_ORDER, DESCRIPTION)
SELECT 1, NULL,           'DEMO_MASTER',  '主数据域',   'DOMAIN', 'UNDEFINED', 1, '演示：L1 主题域分组' FROM DUAL UNION ALL
SELECT 2, 'DEMO_MASTER',  'DEMO_MATERIAL','物料主题域', 'SUBJECT','SUBJECT',   1, '演示：L2 主题域' FROM DUAL UNION ALL
SELECT 3, 'DEMO_MATERIAL','DEMO_ITEM',    '物料主数据', 'TOPIC',  'SUBJECT',   1, '演示：L3 业务对象' FROM DUAL UNION ALL
SELECT 4, 'DEMO_ITEM',    'DEMO_ITEM_ATTR','物料属性',  'ENTITY', 'SUBJECT',   1, '演示：L4 逻辑数据实体（可挂表）' FROM DUAL;

COMMIT;

PROMPT
PROMPT ============================================================
PROMPT  块 4：校验（不通过则下面会报错，不会写入任何数据）
PROMPT ============================================================
DECLARE
  v_err  VARCHAR2(4000) := '';
  n      NUMBER;
BEGIN
  -- ① 必填项
  SELECT COUNT(*) INTO n FROM TMP_DOMAIN_IMPORT
   WHERE DOMAIN_CODE IS NULL OR TRIM(DOMAIN_CODE) IS NULL
      OR DOMAIN_NAME IS NULL OR TRIM(DOMAIN_NAME) IS NULL
      OR NODE_TYPE   IS NULL OR TRIM(NODE_TYPE)   IS NULL;
  IF n > 0 THEN
    SELECT LISTAGG(NVL(DOMAIN_CODE,'(空)'), ',') WITHIN GROUP (ORDER BY SEQ_NO)
      INTO v_err FROM TMP_DOMAIN_IMPORT
     WHERE DOMAIN_CODE IS NULL OR TRIM(DOMAIN_CODE) IS NULL
        OR DOMAIN_NAME IS NULL OR TRIM(DOMAIN_NAME) IS NULL
        OR NODE_TYPE   IS NULL OR TRIM(NODE_TYPE)   IS NULL;
    RAISE_APPLICATION_ERROR(-20001, '存在必填项为空的行：' || v_err);
  END IF;

  -- ② 编码在本批内重复
  SELECT COUNT(*) INTO n FROM (
    SELECT DOMAIN_CODE FROM TMP_DOMAIN_IMPORT
     GROUP BY DOMAIN_CODE HAVING COUNT(*) > 1);
  IF n > 0 THEN
    SELECT LISTAGG(DOMAIN_CODE, ',') WITHIN GROUP (ORDER BY DOMAIN_CODE)
      INTO v_err FROM (
        SELECT DOMAIN_CODE FROM TMP_DOMAIN_IMPORT
         GROUP BY DOMAIN_CODE HAVING COUNT(*) > 1);
    RAISE_APPLICATION_ERROR(-20002, '本批数据中编码重复：' || v_err);
  END IF;

  -- ③ 节点类型非法
  SELECT COUNT(*) INTO n FROM TMP_DOMAIN_IMPORT
   WHERE NODE_TYPE NOT IN ('DOMAIN','FLOW_GROUP','FLOW','SUBJECT','TOPIC','ENTITY');
  IF n > 0 THEN
    RAISE_APPLICATION_ERROR(-20003, '存在非法 NODE_TYPE（仅允许 DOMAIN/FLOW_GROUP/FLOW/SUBJECT/TOPIC/ENTITY）');
  END IF;

  -- ④ 轨道类型非法
  SELECT COUNT(*) INTO n FROM TMP_DOMAIN_IMPORT
   WHERE NVL(TRACK_TYPE,'UNDEFINED') NOT IN ('PROCESS','SUBJECT','UNDEFINED');
  IF n > 0 THEN
    RAISE_APPLICATION_ERROR(-20004, '存在非法 TRACK_TYPE（仅允许 PROCESS/SUBJECT/UNDEFINED）');
  END IF;

  -- ⑤ 父编码既不在本批数据里、也不在库中
  SELECT COUNT(*) INTO n
    FROM TMP_DOMAIN_IMPORT t
   WHERE t.PARENT_CODE IS NOT NULL AND TRIM(t.PARENT_CODE) IS NOT NULL
     AND NOT EXISTS (SELECT 1 FROM TMP_DOMAIN_IMPORT p WHERE p.DOMAIN_CODE = t.PARENT_CODE)
     AND NOT EXISTS (SELECT 1 FROM DG_BUSINESS_DOMAIN d WHERE d.DOMAIN_CODE = t.PARENT_CODE);
  IF n > 0 THEN
    SELECT LISTAGG(DOMAIN_CODE || '→' || PARENT_CODE, ',') WITHIN GROUP (ORDER BY SEQ_NO)
      INTO v_err
      FROM TMP_DOMAIN_IMPORT t
     WHERE t.PARENT_CODE IS NOT NULL AND TRIM(t.PARENT_CODE) IS NOT NULL
       AND NOT EXISTS (SELECT 1 FROM TMP_DOMAIN_IMPORT p WHERE p.DOMAIN_CODE = t.PARENT_CODE)
       AND NOT EXISTS (SELECT 1 FROM DG_BUSINESS_DOMAIN d WHERE d.DOMAIN_CODE = t.PARENT_CODE);
    RAISE_APPLICATION_ERROR(-20005, '父编码不存在：' || v_err);
  END IF;

  -- ⑥ L1 必须有父、非 L1 不能无父
  SELECT COUNT(*) INTO n FROM TMP_DOMAIN_IMPORT
   WHERE NODE_TYPE = 'DOMAIN'
     AND PARENT_CODE IS NOT NULL AND TRIM(PARENT_CODE) IS NOT NULL;
  IF n > 0 THEN
    RAISE_APPLICATION_ERROR(-20006, 'NODE_TYPE=DOMAIN 是 L1 顶层，PARENT_CODE 必须为空');
  END IF;

  SELECT COUNT(*) INTO n FROM TMP_DOMAIN_IMPORT
   WHERE NODE_TYPE <> 'DOMAIN'
     AND (PARENT_CODE IS NULL OR TRIM(PARENT_CODE) IS NULL);
  IF n > 0 THEN
    SELECT LISTAGG(DOMAIN_CODE, ',') WITHIN GROUP (ORDER BY SEQ_NO) INTO v_err
      FROM TMP_DOMAIN_IMPORT
     WHERE NODE_TYPE <> 'DOMAIN'
       AND (PARENT_CODE IS NULL OR TRIM(PARENT_CODE) IS NULL);
    RAISE_APPLICATION_ERROR(-20007, '非 L1 节点必须指定 PARENT_CODE：' || v_err);
  END IF;

  -- PL/SQL 里不能把 SELECT 直接写进表达式，必须先 SELECT INTO
  SELECT COUNT(*) INTO n FROM TMP_DOMAIN_IMPORT;
  DBMS_OUTPUT.PUT_LINE('  √ 校验通过，共 ' || n || ' 个节点待导入');
END;
/

PROMPT
PROMPT ============================================================
PROMPT  块 5：入库（两阶段：先 upsert 节点，再回填父子关系）
PROMPT ============================================================
DECLARE
  n_upd NUMBER := 0;
  n_ins NUMBER := 0;
  n_par NUMBER := 0;
BEGIN
  -- 阶段 A：按 DOMAIN_CODE upsert，PARENT_ID 暂不设（父节点可能还没入库）
  FOR r IN (SELECT * FROM TMP_DOMAIN_IMPORT ORDER BY NODE_TYPE, SEQ_NO) LOOP
    DECLARE
      v_id NUMBER;
    BEGIN
      SELECT ID INTO v_id FROM DG_BUSINESS_DOMAIN
       WHERE DOMAIN_CODE = r.DOMAIN_CODE AND ROWNUM = 1;
      -- 已存在
      UPDATE DG_BUSINESS_DOMAIN
         SET DOMAIN_NAME  = r.DOMAIN_NAME,
             NODE_TYPE    = r.NODE_TYPE,
             TRACK_TYPE   = NVL(r.TRACK_TYPE,'UNDEFINED'),
             SORT_ORDER   = NVL(r.SORT_ORDER,0),
             DESCRIPTION  = NVL(r.DESCRIPTION, DESCRIPTION),
             OWNER_USER   = NVL(r.OWNER_USER,  OWNER_USER),
             UPDATE_TIME  = SYSDATE,
             UPDATE_BY    = 'BULK_IMPORT'
       WHERE ID = v_id;
      n_upd := n_upd + 1;
    EXCEPTION
      WHEN NO_DATA_FOUND THEN
        INSERT INTO DG_BUSINESS_DOMAIN
          (ID, PARENT_ID, DOMAIN_CODE, DOMAIN_NAME, NODE_TYPE, TRACK_TYPE,
           SORT_ORDER, DESCRIPTION, OWNER_USER, CREATE_TIME, UPDATE_TIME, CREATE_BY)
        VALUES
          (SEQ_DG_BUSINESS_DOMAIN.NEXTVAL, NULL, r.DOMAIN_CODE, r.DOMAIN_NAME, r.NODE_TYPE,
           NVL(r.TRACK_TYPE,'UNDEFINED'), NVL(r.SORT_ORDER,0), r.DESCRIPTION, r.OWNER_USER,
           SYSDATE, SYSDATE, 'BULK_IMPORT');
        n_ins := n_ins + 1;
    END;
  END LOOP;

  -- 阶段 B：按父编码回填 PARENT_ID（此时父节点一定都已入库）
  FOR r IN (SELECT * FROM TMP_DOMAIN_IMPORT
             WHERE PARENT_CODE IS NOT NULL AND TRIM(PARENT_CODE) IS NOT NULL) LOOP
    UPDATE DG_BUSINESS_DOMAIN d
       SET d.PARENT_ID = (SELECT p.ID FROM DG_BUSINESS_DOMAIN p
                           WHERE p.DOMAIN_CODE = r.PARENT_CODE AND ROWNUM = 1)
     WHERE d.DOMAIN_CODE = r.DOMAIN_CODE;
    n_par := n_par + SQL%ROWCOUNT;
  END LOOP;

  -- 阶段 C：L1 顶层统一置空父（避免上一轮遗留的脏父ID）
  UPDATE DG_BUSINESS_DOMAIN SET PARENT_ID = NULL
   WHERE DOMAIN_CODE IN (SELECT DOMAIN_CODE FROM TMP_DOMAIN_IMPORT WHERE NODE_TYPE = 'DOMAIN');

  COMMIT;
  DBMS_OUTPUT.PUT_LINE('  √ 新增 ' || n_ins || ' 个，更新 ' || n_upd || ' 个，回填父子关系 ' || n_par || ' 条');
END;
/

PROMPT
PROMPT ============================================================
PROMPT  块 6：自检
PROMPT ============================================================
PROMPT  -- 6.1 本批节点入库结果
SELECT d.ID, NVL(d.PARENT_ID,0) AS PID, d.DOMAIN_CODE, d.DOMAIN_NAME,
       d.NODE_TYPE, p.DOMAIN_CODE AS PARENT_CODE
  FROM DG_BUSINESS_DOMAIN d
  LEFT JOIN DG_BUSINESS_DOMAIN p ON p.ID = d.PARENT_ID
 WHERE d.DOMAIN_CODE IN (SELECT DOMAIN_CODE FROM TMP_DOMAIN_IMPORT)
 ORDER BY NVL(d.PARENT_ID,0), NVL(d.SORT_ORDER,0), d.ID;

PROMPT
PROMPT  -- 6.2 全树层级分布（导入后应看到 L1/L2/L3/L4 的合理分布）
SELECT NVL(NODE_TYPE,'(空)') AS NODE_TYPE, COUNT(*) AS 节点数
  FROM DG_BUSINESS_DOMAIN GROUP BY NODE_TYPE ORDER BY 2 DESC;

PROMPT
PROMPT  -- 6.3 异常检查：非根节点却没有父 / 父ID指向不存在的节点
SELECT COUNT(*) AS 孤儿节点数
  FROM DG_BUSINESS_DOMAIN d
 WHERE d.NODE_TYPE <> 'DOMAIN' AND d.PARENT_ID IS NULL;

SELECT COUNT(*) AS 悬空父ID数
  FROM DG_BUSINESS_DOMAIN d
 WHERE d.PARENT_ID IS NOT NULL
   AND NOT EXISTS (SELECT 1 FROM DG_BUSINESS_DOMAIN p WHERE p.ID = d.PARENT_ID);

PROMPT
PROMPT ============================================================
PROMPT  注意：前端 businessDomainService 对 /business-domain/tree 有 10 分钟缓存，
PROMPT        导入后如页面看不到新节点，等待缓存过期或刷新页面重进。
PROMPT  清理：DROP TABLE TMP_DOMAIN_IMPORT;   （确认导入无误后可删）
PROMPT ============================================================

EXIT
