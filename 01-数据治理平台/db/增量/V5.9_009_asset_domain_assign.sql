-- ============================================================================
--  V5.9_009_asset_domain_assign.sql
--  P2：补业务域体系 + 按表名前缀批量归域 + 负责人按域继承
--
--  ★ 现状（2026-11-13 探查）：
--    616 张表里 593 张"未归域"（96%），只有 23 条有 DOMAIN_ID；
--    且已有业务域仅 3 个真实域（生产制造/质量管理/供应链）+ 1 个脏数据（CODE=1,NAME=2）
--    + 1 个测试域（ces/测试）→ 无法覆盖 616 张表。
--
--  ★ 做法：
--    1) 建规则表 DG_ASSET_DOMAIN_RULE（表名前缀 → 业务域），规则可增删改，归域可重跑
--    2) 按前缀补建 9 个业务域（主数据/流程/系统/产品/生产计划/设计/工艺/供应商/治理/应用/财务/数仓/车间）
--    3) 按规则把 DOMAIN_ID 写到 DG_TABLE_BUSINESS_META，并同步 DG_BUSINESS_OBJECT.BUSINESS_DOMAIN_ID
--    4) 负责人按域继承：域的 OWNER_USER → 表元数据 OWNER_USER（仅填空白，不覆盖人工值）
--
--  ★ 为什么不强行写 OWNER_USER_ID：
--    资产对象 OWNER_USER_ID 是 NUMBER，而 SYS_USER.ID 有 3/6 是非数字串
--    （如 8a58a6b44c275dce014c275dced90000），无法可靠转换。
--    故负责人统一存在元数据侧 OWNER_USER（VARCHAR2，存登录名），资产侧通过
--    BUSINESS_CODE 关联展示；真要存 ID 需先统一用户主键类型，另立项。
--
--  执行环境：docker 容器 oracletrae / PDB=XEPDB1 / schema=LCQD
--  幂等：建表查 ALL_TABLES；域用 MERGE；归域只处理"未归域"的行
-- ============================================================================

SET DEFINE OFF
SET SERVEROUTPUT ON
SET PAGESIZE 140
SET LINESIZE 170

ALTER SESSION SET CURRENT_SCHEMA = LCQD;

-- ===========================================================================
--  块 1：建规则表
-- ===========================================================================
DECLARE
  n NUMBER;
BEGIN
  SELECT COUNT(*) INTO n FROM ALL_TABLES
   WHERE OWNER='LCQD' AND TABLE_NAME='DG_ASSET_DOMAIN_RULE';
  IF n = 0 THEN
    EXECUTE IMMEDIATE '
      CREATE TABLE DG_ASSET_DOMAIN_RULE (
        ID             NUMBER,
        TABLE_PREFIX   VARCHAR2(50)  NOT NULL,
        DOMAIN_ID      NUMBER        NOT NULL,
        DOMAIN_CODE    VARCHAR2(100),
        PRIORITY       NUMBER        DEFAULT 100,
        ENABLED        NUMBER(1)     DEFAULT 1,
        REMARK         VARCHAR2(500),
        CREATE_TIME    DATE          DEFAULT SYSDATE,
        CONSTRAINT PK_DG_ASSET_DOMAIN_RULE PRIMARY KEY (ID),
        CONSTRAINT UK_DG_ASSET_DOMAIN_RULE_PREFIX UNIQUE (TABLE_PREFIX)
      )';
    DBMS_OUTPUT.PUT_LINE('  + 已创建 DG_ASSET_DOMAIN_RULE');
  ELSE
    DBMS_OUTPUT.PUT_LINE('  = DG_ASSET_DOMAIN_RULE 已存在');
  END IF;

  SELECT COUNT(*) INTO n FROM ALL_SEQUENCES
   WHERE SEQUENCE_OWNER='LCQD' AND SEQUENCE_NAME='SEQ_DG_ASSET_DOMAIN_RULE';
  IF n = 0 THEN
    EXECUTE IMMEDIATE 'CREATE SEQUENCE SEQ_DG_ASSET_DOMAIN_RULE START WITH 1 INCREMENT BY 1 NOCACHE';
    DBMS_OUTPUT.PUT_LINE('  + 已创建 SEQ_DG_ASSET_DOMAIN_RULE');
  END IF;
  COMMIT;
END;
/

-- ===========================================================================
--  块 2：补建业务域（幂等：按 DOMAIN_CODE 判断）
--  已有可复用的域：MANUFACTURE(生产制造)、QUALITY(质量管理)、SUPPLY(供应链)
-- ===========================================================================
DECLARE
  TYPE t_dom IS RECORD (code VARCHAR2(100), name VARCHAR2(200), owner VARCHAR2(100));
  TYPE t_doms IS TABLE OF t_dom INDEX BY PLS_INTEGER;
  ds t_doms;
  v_id NUMBER;
  n NUMBER;
BEGIN
  ds(1).code := 'MASTER_DATA';    ds(1).name := '主数据域';      ds(1).owner := 'zhangwei';
  ds(2).code := 'BPM';            ds(2).name := '流程管理域';    ds(2).owner := 'zhangwei';
  ds(3).code := 'SYSTEM';         ds(3).name := '系统管理域';    ds(3).owner := 'admin';
  ds(4).code := 'PRODUCT';        ds(4).name := '产品数据域';    ds(4).owner := 'zhangwei';
  ds(5).code := 'PRODUCTION_PLAN';ds(5).name := '生产计划域';    ds(5).owner := 'zhangwei';
  ds(6).code := 'DESIGN';         ds(6).name := '设计工艺域';    ds(6).owner := 'zhangwei';
  ds(7).code := 'SUPPLIER';       ds(7).name := '供应商管理域';  ds(7).owner := 'wanghao';
  ds(8).code := 'DATA_GOV';       ds(8).name := '数据治理域';    ds(8).owner := 'admin';
  ds(9).code := 'APP_PLATFORM';   ds(9).name := '应用平台域';    ds(9).owner := 'admin';

  FOR i IN 1 .. ds.COUNT LOOP
    SELECT COUNT(*) INTO n FROM DG_BUSINESS_DOMAIN WHERE DOMAIN_CODE = ds(i).code;
    IF n = 0 THEN
      SELECT NVL(MAX(ID),0) + 1 INTO v_id FROM DG_BUSINESS_DOMAIN;
      INSERT INTO DG_BUSINESS_DOMAIN (ID, DOMAIN_CODE, DOMAIN_NAME, NODE_TYPE, OWNER_USER,
                                      SORT_ORDER, CREATE_TIME, UPDATE_TIME)
      VALUES (v_id, ds(i).code, ds(i).name, 'DOMAIN', ds(i).owner,
              i, SYSDATE, SYSDATE);
      DBMS_OUTPUT.PUT_LINE('  + 新建业务域 ' || ds(i).code || ' / ' || ds(i).name || ' (ID=' || v_id || ')');
    ELSE
      DBMS_OUTPUT.PUT_LINE('  = 业务域已存在 ' || ds(i).code);
    END IF;
  END LOOP;
  COMMIT;
END;
/

-- ===========================================================================
--  块 3：写前缀规则（幂等：MERGE by TABLE_PREFIX）
-- ===========================================================================
DECLARE
  TYPE t_rule IS RECORD (prefix VARCHAR2(50), dcode VARCHAR2(100), remark VARCHAR2(200));
  TYPE t_rules IS TABLE OF t_rule INDEX BY PLS_INTEGER;
  rs t_rules;
  v_domain_id NUMBER;
  n NUMBER;
BEGIN
  rs(1).prefix := 'MDS';     rs(1).dcode := 'MASTER_DATA';     rs(1).remark := '主数据（物料/客户/供应商/设备）';
  rs(2).prefix := 'BPM';     rs(2).dcode := 'BPM';             rs(2).remark := '流程平台表';
  rs(3).prefix := 'SYS';     rs(3).dcode := 'SYSTEM';          rs(3).remark := '系统/菜单/权限';
  rs(4).prefix := 'APP';     rs(4).dcode := 'APP_PLATFORM';    rs(4).remark := '应用平台配置';
  rs(5).prefix := 'CPS';     rs(5).dcode := 'PRODUCT';         rs(5).remark := '产品/构型数据';
  rs(6).prefix := 'PPM';     rs(6).dcode := 'PRODUCTION_PLAN'; rs(6).remark := '生产计划';
  rs(7).prefix := 'DMD';     rs(7).dcode := 'DESIGN';          rs(7).remark := '设计模型';
  rs(8).prefix := 'PDM';     rs(8).dcode := 'DESIGN';          rs(8).remark := '工艺设计';
  rs(9).prefix := 'SMS';     rs(9).dcode := 'SUPPLIER';        rs(9).remark := '供应商管理';
  rs(10).prefix := 'DG';     rs(10).dcode := 'DATA_GOV';       rs(10).remark := '数据治理自身';
  rs(11).prefix := 'DWD';    rs(11).dcode := 'PRODUCTION_PLAN';rs(11).remark := '数仓明细（业务主题）';
  rs(12).prefix := 'SC';     rs(12).dcode := 'PRODUCTION_PLAN';rs(12).remark := '生产执行';
  rs(13).prefix := 'FP';     rs(13).dcode := 'SUPPLIER';       rs(13).remark := '供应商财务';
  rs(14).prefix := 'OA';     rs(14).dcode := 'BPM';            rs(14).remark := 'OA 流程';
  rs(15).prefix := 'DYNAMIC';rs(15).dcode := 'APP_PLATFORM';   rs(15).remark := '动态表单';
  rs(16).prefix := 'STORAGE';rs(16).dcode := 'SYSTEM';         rs(16).remark := '存储管理';

  FOR i IN 1 .. rs.COUNT LOOP
    SELECT ID INTO v_domain_id FROM DG_BUSINESS_DOMAIN WHERE DOMAIN_CODE = rs(i).dcode;
    SELECT COUNT(*) INTO n FROM DG_ASSET_DOMAIN_RULE WHERE TABLE_PREFIX = rs(i).prefix;
    IF n = 0 THEN
      INSERT INTO DG_ASSET_DOMAIN_RULE (ID, TABLE_PREFIX, DOMAIN_ID, DOMAIN_CODE, PRIORITY, ENABLED, REMARK, CREATE_TIME)
      VALUES (SEQ_DG_ASSET_DOMAIN_RULE.NEXTVAL, rs(i).prefix, v_domain_id, rs(i).dcode, 100, 1, rs(i).remark, SYSDATE);
    ELSE
      UPDATE DG_ASSET_DOMAIN_RULE
         SET DOMAIN_ID = v_domain_id, DOMAIN_CODE = rs(i).dcode, REMARK = rs(i).remark
       WHERE TABLE_PREFIX = rs(i).prefix;
    END IF;
  END LOOP;
  COMMIT;
  DBMS_OUTPUT.PUT_LINE('  + 前缀规则已写入/更新');
END;
/

-- ===========================================================================
--  块 4：按规则归域（只处理未归域的表，不覆盖人工指定）
-- ===========================================================================
DECLARE
  n NUMBER;
BEGIN
  UPDATE DG_TABLE_BUSINESS_META m
     SET m.DOMAIN_ID = (
           SELECT r.DOMAIN_ID
             FROM DG_ASSET_DOMAIN_RULE r
            WHERE r.ENABLED = 1
              AND UPPER(m.TABLE_NAME) LIKE r.TABLE_PREFIX || '%'
              AND ROWNUM = 1
         ),
         m.UPDATE_TIME = SYSDATE,
         m.UPDATE_BY = 'AUTO_ASSIGN_DOMAIN'
   WHERE m.DOMAIN_ID IS NULL
     AND EXISTS (
           SELECT 1 FROM DG_ASSET_DOMAIN_RULE r
            WHERE r.ENABLED = 1
              AND UPPER(m.TABLE_NAME) LIKE r.TABLE_PREFIX || '%'
         );
  n := SQL%ROWCOUNT;
  DBMS_OUTPUT.PUT_LINE('  元数据归域: ' || n || ' 条');

  -- 同步到资产对象
  UPDATE DG_BUSINESS_OBJECT o
     SET o.BUSINESS_DOMAIN_ID = (
           SELECT m.DOMAIN_ID FROM DG_TABLE_BUSINESS_META m
            WHERE UPPER(m.TABLE_NAME) = UPPER(o.BUSINESS_CODE)
         ),
         o.UPDATE_TIME = SYSDATE
   WHERE o.BUSINESS_DOMAIN_ID IS NULL
     AND EXISTS (
           SELECT 1 FROM DG_TABLE_BUSINESS_META m
            WHERE UPPER(m.TABLE_NAME) = UPPER(o.BUSINESS_CODE)
              AND m.DOMAIN_ID IS NOT NULL
         );
  n := SQL%ROWCOUNT;
  DBMS_OUTPUT.PUT_LINE('  资产归域: ' || n || ' 条');
  COMMIT;
END;
/

-- ===========================================================================
--  块 5：负责人按域继承（只填空白，不覆盖人工值）
-- ===========================================================================
DECLARE
  n NUMBER;
BEGIN
  UPDATE DG_TABLE_BUSINESS_META m
     SET m.OWNER_USER = (SELECT d.OWNER_USER FROM DG_BUSINESS_DOMAIN d WHERE d.ID = m.DOMAIN_ID),
         m.UPDATE_TIME = SYSDATE,
         m.UPDATE_BY = 'INHERIT_DOMAIN_OWNER'
   WHERE (m.OWNER_USER IS NULL OR TRIM(m.OWNER_USER) IS NULL)
     AND m.DOMAIN_ID IS NOT NULL
     AND EXISTS (
           SELECT 1 FROM DG_BUSINESS_DOMAIN d
            WHERE d.ID = m.DOMAIN_ID
              AND d.OWNER_USER IS NOT NULL
              AND TRIM(d.OWNER_USER) IS NOT NULL
         );
  n := SQL%ROWCOUNT;
  DBMS_OUTPUT.PUT_LINE('  负责人继承: ' || n || ' 条');
  COMMIT;
END;
/

PROMPT
PROMPT ============================================================
PROMPT  自检 1：归域覆盖率
PROMPT ============================================================
SELECT COUNT(*) AS 总数,
       SUM(CASE WHEN DOMAIN_ID IS NOT NULL THEN 1 ELSE 0 END) AS 已归域,
       ROUND(SUM(CASE WHEN DOMAIN_ID IS NOT NULL THEN 1 ELSE 0 END)*100.0/COUNT(*),1) AS 覆盖率
  FROM DG_TABLE_BUSINESS_META;

PROMPT
PROMPT  自检 2：各域分布
PROMPT ============================================================
SELECT d.DOMAIN_CODE, d.DOMAIN_NAME, COUNT(m.ID) AS 表数
  FROM DG_BUSINESS_DOMAIN d
  LEFT JOIN DG_TABLE_BUSINESS_META m ON m.DOMAIN_ID = d.ID
 WHERE d.NODE_TYPE = 'DOMAIN'
 GROUP BY d.DOMAIN_CODE, d.DOMAIN_NAME
 ORDER BY 3 DESC;

PROMPT
PROMPT  自检 3：负责人覆盖 + 两表一致性
PROMPT ============================================================
SELECT (SELECT COUNT(*) FROM DG_TABLE_BUSINESS_META) AS 元数据数,
       (SELECT COUNT(*) FROM DG_TABLE_BUSINESS_META WHERE OWNER_USER IS NOT NULL) AS 有负责人,
       (SELECT COUNT(*) FROM DG_BUSINESS_OBJECT WHERE BUSINESS_DOMAIN_ID IS NOT NULL) AS 资产有域,
       (SELECT COUNT(*) FROM DG_TABLE_BUSINESS_META m JOIN DG_BUSINESS_OBJECT o
          ON o.BUSINESS_CODE = m.TABLE_NAME
         WHERE NVL(m.DOMAIN_ID,-1) <> NVL(o.BUSINESS_DOMAIN_ID,-1)) AS 域不一致;

EXIT
