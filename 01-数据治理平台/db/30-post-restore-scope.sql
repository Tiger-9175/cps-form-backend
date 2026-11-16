-- ============================================================
--  CPS_FORM Oracle XE 空库初始化 · 第 3 步：治理边界纳管（幂等）
--
--  执行时机：紧接 20-restore.sh 的 impdp 之后（entrypoint 按文件名字典序执行）。
--  执行身份：sqlplus / as sysdba（本文件用全限定名操作 DATA_GOVERNANCE）。
--
--  ★ 为什么需要这一步（2026-09-20 实测踩坑）：
--    QUALITY_MONITOR_SCOPE 是「治理受控库清单」，也是各 Mapper 中 owner 过滤条件的
--    唯一取值来源，例如：
--        WHERE OWNER IN (SELECT SCOPE_NAME FROM QUALITY_MONITOR_SCOPE
--                         WHERE SCOPE_TYPE='SCHEMA' AND ENABLED=1)
--    一旦该表为空，下列模块会【全部返回空数据】而接口本身仍 200 OK：
--        元数据工作台 /schema/tree、/schema/columns-batch
--        数据质量检查与监控条目候选库
--        字段血缘、治理评分、业务元数据
--    症状：页面「没有数据」，排查时最容易误判成「接口取数逻辑写错」。
--
--    dump（cpsbk_01.dmp）里这张表是空的 —— 因为导出时该环境从未做过纳管，
--    所以空卷重建后【必然】再次全平台无数据。本脚本把这一步自动化。
--
--  纳管范围：CPS5ALL、CPS_MDS（项目既定治理边界）。
--            DATA_GOVERNANCE 是治理库自身，不作为被治理对象；
--            LCQD / CPS_BD / CPS_WMS 等为空 schema，不纳入。
--  幂等保证：仅当「已启用库数 = 0」时才写入；已配置则原样跳过，
--            不会覆盖或追加，可安全重复执行。
-- ============================================================

ALTER SESSION SET CONTAINER = XEPDB1;
SET SERVEROUTPUT ON SIZE UNLIMITED
SET FEEDBACK OFF
SET PAGESIZE 200
SET LINESIZE 200

DECLARE
  v_tab_exists NUMBER;
  v_enabled    NUMBER;
  v_added      NUMBER := 0;
BEGIN
  SELECT COUNT(*) INTO v_tab_exists
    FROM ALL_TABLES
   WHERE OWNER = 'DATA_GOVERNANCE'
     AND TABLE_NAME = 'QUALITY_MONITOR_SCOPE';

  IF v_tab_exists = 0 THEN
    DBMS_OUTPUT.PUT_LINE('CPS-INIT[scope]: QUALITY_MONITOR_SCOPE 不存在（dump 未导入？）-> 跳过纳管');
    RETURN;
  END IF;

  EXECUTE IMMEDIATE
    'SELECT COUNT(*) FROM DATA_GOVERNANCE.QUALITY_MONITOR_SCOPE '
    || 'WHERE SCOPE_TYPE = ''SCHEMA'' AND ENABLED = 1'
    INTO v_enabled;

  IF v_enabled > 0 THEN
    DBMS_OUTPUT.PUT_LINE('CPS-INIT[scope]: 已启用 ' || v_enabled || ' 个受控库，本次跳过（幂等）');
    RETURN;
  END IF;

  FOR u IN (
    SELECT u.USERNAME AS NM,
           (SELECT COUNT(*) FROM ALL_TABLES t WHERE t.OWNER = u.USERNAME) AS CNT
      FROM ALL_USERS u
     WHERE u.USERNAME IN ('CPS5ALL', 'CPS_MDS')
     ORDER BY u.USERNAME
  ) LOOP
    IF u.CNT > 0 THEN
      EXECUTE IMMEDIATE
        'INSERT INTO DATA_GOVERNANCE.QUALITY_MONITOR_SCOPE '
        || '(ID, SCOPE_TYPE, SCOPE_NAME, TABLE_CNT, STATUS, ENABLED, DISCOVERED_AT, '
        || ' CONFIRMED_BY, CONFIRMED_AT, REMARK, CREATE_TIME, UPDATE_TIME) '
        || 'VALUES (DATA_GOVERNANCE.SEQ_QUALITY_MONITOR_SCOPE.NEXTVAL, ''SCHEMA'', :1, :2, '
        || '        ''ENABLED'', 1, SYSDATE, ''INIT'', SYSDATE, ''空卷重建自动纳管'', SYSDATE, SYSDATE)'
        USING u.NM, u.CNT;
      v_added := v_added + 1;
      DBMS_OUTPUT.PUT_LINE('CPS-INIT[scope]: 已纳管 ' || u.NM || '（' || u.CNT || ' 张表）');
    ELSE
      DBMS_OUTPUT.PUT_LINE('CPS-INIT[scope]: 跳过 ' || u.NM || '（库内无对象）');
    END IF;
  END LOOP;

  DBMS_OUTPUT.PUT_LINE('CPS-INIT[scope]: 本次共纳管 ' || v_added || ' 个库');

EXCEPTION
  WHEN OTHERS THEN
    -- 不因纳管失败中断容器启动；用户可登录后在「监控配置 -> 监控范围」手工纳管
    DBMS_OUTPUT.PUT_LINE('CPS-INIT[scope]: 纳管失败 -> ' || SQLERRM
                         || '（不影响容器启动，可在界面手工纳管）');
END;
/

PROMPT === scope 清单（期望 ENABLED=1 两行：CPS5ALL / CPS_MDS）===
COL SCOPE_NAME FOR A22
COL STATUS FOR A12
SELECT SCOPE_NAME, TABLE_CNT, STATUS, ENABLED
  FROM DATA_GOVERNANCE.QUALITY_MONITOR_SCOPE
 ORDER BY SCOPE_NAME;
