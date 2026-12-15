-- ============================================================================
--  12-portal-menu-switch.sql
--  门户菜单切换：隐藏旧「标注协作」(cps-an)，启用「标注协作 V2」(cps-an2)
--
--  前置：
--    · 已执行 11-portal-menu-dp.sql（cps-an2 菜单 20 行，含 15 个叶子）
--    · 已执行 V10.0_007_dp_legacy_migration.sql（存量数据集/模板/规范）
--
--  执行：
--    docker exec -e NLS_LANG=AMERICAN_AMERICA.AL32UTF8 oracletrae \
--      sqlplus -S -L CPS5ALL/CPS5ALL@//localhost:1521/XEPDB1 @/tmp/12-portal-menu-switch.sql
--
--  幂等：重复执行结果一致
--  回滚：
--    UPDATE APP_MENU SET IS_HIDDEN='0' WHERE MENU_CODE='cps-an';
--    UPDATE APP_MENU SET IS_HIDDEN='1' WHERE MENU_CODE='cps-an2';
--    COMMIT;
-- ============================================================================

SET SERVEROUTPUT ON
SET PAGESIZE 200
SET LINESIZE 200

UPDATE APP_MENU SET IS_HIDDEN = '1', LAST_UPDATE_DATE = SYSDATE WHERE MENU_CODE = 'cps-an';
UPDATE APP_MENU SET IS_HIDDEN = '0', LAST_UPDATE_DATE = SYSDATE WHERE MENU_CODE = 'cps-an2';

-- 模块目录调整：新前端页面迁至 avicit/form/dataproduct，修正 cps-an2 叶子组件路径
UPDATE APP_MENU
   SET COMPONENT = 'project/pages/avicit/form/dataproduct/index/DataProductIndex',
       LAST_UPDATE_DATE = SYSDATE
 WHERE MENU_CODE LIKE 'cps-an2.%'
   AND COMPONENT = 'project/pages/avicit/dataproduct/index/DataProductIndex';

COMMIT;

PROMPT ============================================================
PROMPT  自检：cps-an 应为 1（隐藏），cps-an2 应为 0（显示）
PROMPT ============================================================
SELECT MENU_CODE, MENU_NAME, IS_HIDDEN, CPS_MENU_STATUS
  FROM APP_MENU
 WHERE MENU_CODE IN ('cps-an', 'cps-an2')
 ORDER BY MENU_CODE;

PROMPT ============================================================
PROMPT  自检：cps-an2 叶子组件路径（期望 form/dataproduct，异常 0 行）
PROMPT ============================================================
SELECT COUNT(*) AS OLD_PATH_CNT
  FROM APP_MENU
 WHERE MENU_CODE LIKE 'cps-an2.%'
   AND COMPONENT = 'project/pages/avicit/dataproduct/index/DataProductIndex';
