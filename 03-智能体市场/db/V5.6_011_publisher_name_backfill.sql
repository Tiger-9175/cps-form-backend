-- ============================================================
-- 智能体市场 - 发布人姓名回填（V5.6_011）
--
-- 现象：内网部署后「智能体中心管理」报表的「发布人」列为空，或显示成一串用户 ID。
-- 原因：
--   1) 内网前端 SDK 只拿得到用户 ID，请求头没有 X-User-Name；
--   2) 旧逻辑在姓名为空时把 publisherId 直接写进 PUBLISHER_NAME；
--   3) 编辑接口曾无条件覆盖 PUBLISHER_NAME，前端编辑表单不带该字段 → 一次编辑就清空。
--
-- 本脚本：把 PUBLISHER_NAME 为空 / 等于 ID 的历史数据，按平台用户表补成真实姓名。
-- 代码侧已同步修复写入与更新逻辑，本脚本只处理存量。
--
-- 幂等：可重复执行（只更新仍为空的记录）。
-- 依赖：CPS5ALL.SYS_USER 可读；无权限时整段跳过并打印提示。
-- ============================================================

SET SERVEROUTPUT ON

ALTER SESSION SET CURRENT_SCHEMA = LCQD;

DECLARE
    v_plat NUMBER;
    v_cnt  NUMBER;
BEGIN
    SELECT COUNT(*) INTO v_plat FROM ALL_TABLES
     WHERE OWNER = 'CPS5ALL' AND TABLE_NAME = 'SYS_USER';

    IF v_plat = 0 THEN
        DBMS_OUTPUT.PUT_LINE('[V5.6_011] CPS5ALL.SYS_USER 不可见，跳过回填');
        RETURN;
    END IF;

    UPDATE DG_AGENT a
       SET a.PUBLISHER_NAME = (
           SELECT u.NAME FROM CPS5ALL.SYS_USER u WHERE u.ID = a.PUBLISHER_ID
       )
     WHERE (a.PUBLISHER_NAME IS NULL
            OR TRIM(a.PUBLISHER_NAME) IS NULL
            OR a.PUBLISHER_NAME = a.PUBLISHER_ID)
       AND EXISTS (SELECT 1 FROM CPS5ALL.SYS_USER u WHERE u.ID = a.PUBLISHER_ID);
    v_cnt := SQL%ROWCOUNT;

    COMMIT;
    DBMS_OUTPUT.PUT_LINE('[V5.6_011] 发布人姓名回填完成：' || v_cnt || ' 行');
END;
/

-- 自检：仍为空或仍等于 ID 的行（应只剩平台里查不到的用户）
SELECT ID, AGENT_NAME, PUBLISHER_ID, PUBLISHER_NAME
  FROM DG_AGENT
 WHERE PUBLISHER_NAME IS NULL OR PUBLISHER_NAME = PUBLISHER_ID
 ORDER BY ID;
