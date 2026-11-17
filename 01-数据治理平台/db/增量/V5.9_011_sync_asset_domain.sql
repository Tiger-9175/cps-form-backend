-- ============================================================================
--  V5.9_011_sync_asset_domain.sql
--  修复「资产总览业务域不联动」的存量不一致数据
--
--  ★ 现象（2026-11-13 用户反馈）：
--    三处应展示同一份"数据架构"归属：
--      ① 元数据工作台的业务域标签          → DG_TABLE_BUSINESS_META.DOMAIN_ID
--      ② 配置与字典「关联数据资产」         → DG_TABLE_BUSINESS_META.DOMAIN_ID
--      ③ 资产总览 / 资产目录的业务域列      → DG_BUSINESS_OBJECT.BUSINESS_DOMAIN_ID
--    改域后 ① ② 联动，③ 不联动。
--
--  ★ 根因：
--    TableBusinessMetaService#saveTableMeta 只写元数据表，从未同步资产对象。
--    已在代码中补双写（BusinessObjectDao#syncDomainByBusinessCode），
--    本脚本负责修正历史数据 —— 以元数据表为准（它是"关联数据资产"的真源）。
--
--  ★ 实测：616 对中 18 对不一致，全部是"元数据已移出域、资产侧仍指向旧域"。
--
--  执行环境：docker 容器 oracletrae / PDB=XEPDB1 / schema=LCQD
--  幂等：只处理两表仍不一致的行
-- ============================================================================

SET DEFINE OFF
SET SERVEROUTPUT ON
SET PAGESIZE 120
SET LINESIZE 160

ALTER SESSION SET CURRENT_SCHEMA = LCQD;

DECLARE
  n_before NUMBER;
  n_fix    NUMBER;
BEGIN
  SELECT COUNT(*) INTO n_before
    FROM DG_TABLE_BUSINESS_META m
    JOIN DG_BUSINESS_OBJECT o ON UPPER(o.BUSINESS_CODE) = UPPER(m.TABLE_NAME)
   WHERE NVL(m.DOMAIN_ID,-1) <> NVL(o.BUSINESS_DOMAIN_ID,-1);
  DBMS_OUTPUT.PUT_LINE('不一致（修复前）: ' || n_before || ' 对');

  UPDATE DG_BUSINESS_OBJECT o
     SET o.BUSINESS_DOMAIN_ID = (
           SELECT m.DOMAIN_ID FROM DG_TABLE_BUSINESS_META m
            WHERE UPPER(m.TABLE_NAME) = UPPER(o.BUSINESS_CODE)
         ),
         o.UPDATE_TIME = SYSDATE
   WHERE EXISTS (
           SELECT 1 FROM DG_TABLE_BUSINESS_META m
            WHERE UPPER(m.TABLE_NAME) = UPPER(o.BUSINESS_CODE)
              AND NVL(m.DOMAIN_ID,-1) <> NVL(o.BUSINESS_DOMAIN_ID,-1)
         );
  n_fix := SQL%ROWCOUNT;
  DBMS_OUTPUT.PUT_LINE('本次修正: ' || n_fix || ' 条');
  COMMIT;
END;
/

PROMPT
PROMPT ============================================================
PROMPT  自检：两表域字段一致性（期望 不一致数 = 0）
PROMPT ============================================================
SELECT COUNT(*) AS 配对总数,
       SUM(CASE WHEN NVL(m.DOMAIN_ID,-1) <> NVL(o.BUSINESS_DOMAIN_ID,-1) THEN 1 ELSE 0 END) AS 不一致数
  FROM DG_TABLE_BUSINESS_META m
  JOIN DG_BUSINESS_OBJECT o ON UPPER(o.BUSINESS_CODE) = UPPER(m.TABLE_NAME);

PROMPT
PROMPT  各业务域资产分布（资产总览口径）
PROMPT ============================================================
SELECT NVL(d.DOMAIN_NAME,'(未归域)') AS 业务域, COUNT(*) AS 资产数
  FROM DG_BUSINESS_OBJECT o
  LEFT JOIN DG_BUSINESS_DOMAIN d ON d.ID = o.BUSINESS_DOMAIN_ID
 GROUP BY d.DOMAIN_NAME
 ORDER BY 2 DESC;

EXIT
