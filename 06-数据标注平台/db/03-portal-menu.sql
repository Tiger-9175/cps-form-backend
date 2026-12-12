-- ============================================================================
--  03-portal-menu.sql
--  门户菜单增量：在 root_portal 下新增一级菜单「标注协作」(cps-an)，
--  与「数据治理 cps-dg」「成果共享 cps-rs」「智能体中心 cps-ac」同级。
--
--  层级（三级结构，同 61/62）：
--    root_portal (LEVEL=1)
--      ├─ ... cps-dg / cps-rs / cps-ac / cps-cb ...
--      └─ 标注协作 cps-an (LEVEL=2, TREE_SORT=10)
--           ├─ 任务协作 business (LEVEL=3)
--           │    ├─ task-market  任务广场   (LEVEL=4)  /antaskmarket
--           │    ├─ my-tasks     我的任务   (LEVEL=4)  /anmytasks
--           │    ├─ workspace    标注工作台 (LEVEL=4)  /anworkspace
--           │    └─ wallet       我的积分   (LEVEL=4)  /anwallet
--           ├─ 任务运营 task-ops (LEVEL=3)
--           │    ├─ dashboard    运营看板 (LEVEL=4)  /andashboard
--           │    ├─ task-manage  任务管理 (LEVEL=4)  /antaskmanage
--           │    ├─ template     模板管理 (LEVEL=4)  /antemplate
--           │    ├─ dataset      数据集管理 (LEVEL=4) /andataset
--           │    ├─ release      数据集发布 (LEVEL=4) /anrelease
--           │    └─ catalog      资产目录   (LEVEL=4) /ancatalog
--           └─ 质量与结算 quality (LEVEL=3)
--                ├─ qc           质检中心 (LEVEL=4)  /anqc
--                ├─ eval-set     评测集   (LEVEL=4)  /anevalset
--                ├─ feedback     反馈中心 (LEVEL=4)  /anfeedback
--                └─ settlement   结算中心 (LEVEL=4)  /ansettlement
--
--  约定（与 DG/RS/AC 完全一致）：
--    · 叶子直连：COMPONENT='project/pages/avicit/form/annotation/index/AnnotationIndex'
--      OFF_SITE_REDIRECT=NULL、CPS_MENU_OPEN_MODE='mainframe'、APP_ID='1'、MICRO_APP_ID=NULL
--    · MENU_URL='/an' + 去连字符 path，壳按 path 反解菜单
--    · 分组节点 MENU_URL / COMPONENT 均 NULL、TREE_LEAF='N'
--
--  幂等：无条件先删 cps-an% 再插入
--  回滚：DELETE FROM APP_MENU WHERE MENU_CODE LIKE 'cps-an%'; COMMIT;
--  ★ SQL*Plus 陷阱：URL 含 & 需 SET DEFINE OFF（本脚本无 &，仍保留以防后续修改）
-- ============================================================================

SET DEFINE OFF
SET SERVEROUTPUT ON
SET PAGESIZE 200
SET LINESIZE 220

ALTER SESSION SET CONTAINER = XEPDB1;
ALTER SESSION SET CURRENT_SCHEMA = CPS5ALL;

DECLARE
  v_root     CONSTANT VARCHAR2(50) := '8a58a6d96c9d56f5016c9d69e815014a';  -- root_portal
  v_an       CONSTANT VARCHAR2(50) := 'an0000000000000000000000000000';    -- 一级「标注协作」
  v_root_pfx CONSTANT VARCHAR2(20) := '000001';
  v_an_sort  CONSTANT NUMBER       := 10;                                   -- 紧随 cps-cn(9)
  v_comp     CONSTANT VARCHAR2(200) := 'project/pages/avicit/form/annotation/index/AnnotationIndex';
BEGIN
  DELETE FROM APP_MENU WHERE MENU_CODE LIKE 'cps-an%';

  -- 一级菜单
  INSERT INTO APP_MENU (
    ID, LAST_UPDATE_DATE, LAST_UPDATED_BY, CREATION_DATE, CREATED_BY, LAST_UPDATE_IP,
    VERSION, MENU_CODE, PARENT_ID, MENU_URL, COMPONENT, IN_SITE_REDIRECT, IS_ROUTE,
    MENU_NAME, IS_KEEP_ALIVE, MENU_ICON, OFF_SITE_REDIRECT, TREE_SORT, ORG_IDENTITY,
    APP_ID, IS_HIDDEN, MENU_MARK, PERM_NUM, TREE_PATH, TREE_SORTS, TREE_LEAF, TREE_LEVEL,
    MENU_TYPE, CPS_MENU_OPEN_MODE, CPS_MENU_STATUS, SITE_TYPE, DISABLE_SAND_CSS,
    DISABLE_SAND_BOX, MICRO_APP_ID, SAN_YUAN_INIT_MENU, REF_MENU_ID, MAIN_SITE
  ) VALUES (
    v_an, SYSDATE, '1', SYSDATE, '1', '127.0.0.1',
    1, 'cps-an', v_root, NULL, NULL, NULL, '1',
    '标注协作', '1', 'apps-line', NULL, v_an_sort, 'ORG_ROOT',
    '1', '0', NULL, 0, v_root || '/' || v_an, v_root_pfx || '/' || LPAD(v_an_sort, 6, '0'),
    'N', 2,
    '1', 'mainframe', '1', '0', '0',
    '0', NULL, '0', NULL, '1');

  -- 二级分组
  INSERT INTO APP_MENU (
    ID, LAST_UPDATE_DATE, LAST_UPDATED_BY, CREATION_DATE, CREATED_BY, LAST_UPDATE_IP,
    VERSION, MENU_CODE, PARENT_ID, MENU_URL, COMPONENT, IN_SITE_REDIRECT, IS_ROUTE,
    MENU_NAME, IS_KEEP_ALIVE, MENU_ICON, OFF_SITE_REDIRECT, TREE_SORT, ORG_IDENTITY,
    APP_ID, IS_HIDDEN, MENU_MARK, PERM_NUM, TREE_PATH, TREE_SORTS, TREE_LEAF, TREE_LEVEL,
    MENU_TYPE, CPS_MENU_OPEN_MODE, CPS_MENU_STATUS, SITE_TYPE, DISABLE_SAND_CSS,
    DISABLE_SAND_BOX, MICRO_APP_ID, SAN_YUAN_INIT_MENU, REF_MENU_ID, MAIN_SITE
  )
  SELECT 'anG' || LPAD(g.GRP_SORT, 29, '0'),
         SYSDATE, '1', SYSDATE, '1', '127.0.0.1',
         1, 'cps-an.' || g.GRP_KEY, v_an, NULL, NULL, NULL, '1',
         g.GRP_NAME, '1', 'apps-line', NULL, g.GRP_SORT, 'ORG_ROOT',
         '1', '0', NULL, 0,
         v_root || '/' || v_an || '/anG' || LPAD(g.GRP_SORT, 29, '0'),
         v_root_pfx || '/' || LPAD(v_an_sort, 6, '0') || '/' || LPAD(g.GRP_SORT, 6, '0'),
         'N', 3,
         '1', 'mainframe', '1', '0', '0',
         '0', NULL, '0', NULL, '1'
    FROM (
      SELECT '10' AS GRP_SORT, 'business' AS GRP_KEY, '任务协作' AS GRP_NAME FROM DUAL UNION ALL
      SELECT '20',             'task-ops',            '任务运营'              FROM DUAL UNION ALL
      SELECT '30',             'quality',             '质量与结算'            FROM DUAL
    ) g;

  -- 四级叶子
  INSERT INTO APP_MENU (
    ID, LAST_UPDATE_DATE, LAST_UPDATED_BY, CREATION_DATE, CREATED_BY, LAST_UPDATE_IP,
    VERSION, MENU_CODE, PARENT_ID, MENU_URL, COMPONENT, IN_SITE_REDIRECT, IS_ROUTE,
    MENU_NAME, IS_KEEP_ALIVE, MENU_ICON, OFF_SITE_REDIRECT, TREE_SORT, ORG_IDENTITY,
    APP_ID, IS_HIDDEN, MENU_MARK, PERM_NUM, TREE_PATH, TREE_SORTS, TREE_LEAF, TREE_LEVEL,
    MENU_TYPE, CPS_MENU_OPEN_MODE, CPS_MENU_STATUS, SITE_TYPE, DISABLE_SAND_CSS,
    DISABLE_SAND_BOX, MICRO_APP_ID, SAN_YUAN_INIT_MENU, REF_MENU_ID, MAIN_SITE
  )
  SELECT 'anL' || LPAD(x.SEQ, 29, '0'),
         SYSDATE, '1', SYSDATE, '1', '127.0.0.1',
         1, 'cps-an.' || x.ITEM_PATH, 'anG' || LPAD(x.GRP_SORT, 29, '0'),
         '/an' || REPLACE(x.ITEM_PATH, '-', ''),
         v_comp,
         NULL, '1',
         x.ITEM_TITLE, '1', x.ITEM_ICON,
         NULL,
         x.ITEM_SORT, 'ORG_ROOT',
         '1', '0', NULL, 0,
         v_root || '/' || v_an || '/anG' || LPAD(x.GRP_SORT, 29, '0')
                || '/anL' || LPAD(x.SEQ, 29, '0'),
         v_root_pfx || '/' || LPAD(v_an_sort, 6, '0') || '/' || LPAD(x.GRP_SORT, 6, '0')
                    || '/' || LPAD(x.ITEM_SORT, 6, '0'),
         'Y', 4,
         '1', 'mainframe', '1', '0', '0',
         '0', NULL, '0', NULL, '1'
    FROM (
      SELECT ROWNUM AS SEQ,
             REGEXP_SUBSTR(c.COLUMN_VALUE, '[^|]+', 1, 1) AS GRP_SORT,
             REGEXP_SUBSTR(c.COLUMN_VALUE, '[^|]+', 1, 2) AS ITEM_SORT,
             REGEXP_SUBSTR(c.COLUMN_VALUE, '[^|]+', 1, 3) AS ITEM_PATH,
             REGEXP_SUBSTR(c.COLUMN_VALUE, '[^|]+', 1, 4) AS ITEM_TITLE,
             REGEXP_SUBSTR(c.COLUMN_VALUE, '[^|]+', 1, 5) AS ITEM_ICON
        FROM TABLE(sys.odcivarchar2list(
          '10|10|task-market|任务广场|apps-line',
          '10|20|my-tasks|我的任务|check-task',
          '10|30|workspace|标注工作台|edit-box-line',
          '10|40|wallet|我的积分|receipts',
          '20|10|dashboard|运营看板|data-view',
          '20|20|task-manage|任务管理|component-table',
          '20|30|template|模板管理|file',
          '20|40|dataset|数据集管理|storage',
          '20|45|release|数据集发布|cloud-upload',
          '20|48|catalog|资产目录|folder-open',
          '30|10|qc|质检中心|check-task',
          '30|20|eval-set|评测集|experiment',
          '30|30|feedback|反馈中心|message',
          '30|40|settlement|结算中心|receipts'
        )) c
    ) x;

  COMMIT;
  DBMS_OUTPUT.PUT_LINE('CPS-INIT[an-menu]: 「标注协作」(cps-an) 写入完成（1 一级 + 3 分组 + 14 叶子）');
EXCEPTION
  WHEN OTHERS THEN
    ROLLBACK;
    DBMS_OUTPUT.PUT_LINE('CPS-INIT[an-menu]: 失败 -> ' || SQLERRM);
    RAISE;
END;
/

PROMPT ============================================================
PROMPT  自检1：一级菜单并列
PROMPT ============================================================
SELECT TREE_SORT, MENU_NAME, MENU_CODE, TREE_LEVEL, TREE_LEAF
  FROM CPS5ALL.APP_MENU
 WHERE PARENT_ID = '8a58a6d96c9d56f5016c9d69e815014a'
 ORDER BY TREE_SORT;

PROMPT ============================================================
PROMPT  自检2：cps-an 明细（期望 18 行）
PROMPT ============================================================
SELECT MENU_CODE, MENU_NAME, TREE_LEVEL, MENU_URL, TREE_SORT
  FROM CPS5ALL.APP_MENU
 WHERE MENU_CODE LIKE 'cps-an%'
 ORDER BY TREE_LEVEL, TREE_SORT;

PROMPT ============================================================
PROMPT  自检3：叶子字段合规（期望 0 行异常）
PROMPT ============================================================
SELECT MENU_CODE, MENU_NAME
  FROM CPS5ALL.APP_MENU
 WHERE MENU_CODE LIKE 'cps-an.%' AND TREE_LEVEL = 4
   AND (MENU_URL IS NULL OR COMPONENT IS NULL OR APP_ID <> '1'
        OR CPS_MENU_OPEN_MODE <> 'mainframe' OR MICRO_APP_ID IS NOT NULL
        OR OFF_SITE_REDIRECT IS NOT NULL
        OR COMPONENT <> 'project/pages/avicit/form/annotation/index/AnnotationIndex');
