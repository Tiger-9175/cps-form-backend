-- ============================================================================
--  V5.9_003_normalize_element_format.sql
--  规范化 5 个数据元的 DATA_FORMAT，使「标准驱动质量规则」能覆盖全部锚点
--
--  背景（来自覆盖率看板）：
--    19 个数据元锚点中，5 个无法生成规则，原因是 DATA_FORMAT 写的是
--    「类型描述」而不是「可校验的格式」：
--      DE-0004 物料大类   64 位标识      → 无正则、无码表
--      DE-0007 计量单位   64 位标识      → 同上
--      DE-0009 BOM 生效日期 YYYY-MM-DD   → 是格式说明，不是正则
--      DE-0006 计划价     NUMBER(20,7)   → 数值类型（生成器已扩展支持）
--      DE-0008 BOM 用量   NUMBER(20,7)   → 同上
--
--  本次只改「标识符 / 日期」三条为等价正则；NUMBER 两条保留原样，
--  由生成器按精度推算范围（见 QualityRuleService#buildDerivedRules）。
--
--  ★ 正则取值说明：
--    标识符 ^[A-Za-z0-9_-]{1,64}$ —— 对应原「64 位标识」，允许字母数字下划线连字符
--    日期   ^[0-9]{4}-(0[1-9]|1[0-2])-(0[1-9]|[12][0-9]|3[01])$ —— 严格的 YYYY-MM-DD
--    两者都只放宽不收紧：原定义未限制字符集，此处取最常见的标识符字符集。
--    若业务实际存在中文/空格等字符，需按实际调整，否则检查会报格式问题。
--
--  执行环境：docker 容器 oracletrae / PDB=XEPDB1 / schema=LCQD
--  幂等：按 ELEMENT_CODE 更新，可重复执行
--  回滚：文件末尾附原值
-- ============================================================================

SET DEFINE OFF
SET SERVEROUTPUT ON
SET PAGESIZE 120
SET LINESIZE 200

ALTER SESSION SET CURRENT_SCHEMA = LCQD;

DECLARE
  n NUMBER;
BEGIN
  UPDATE DG_DATA_ELEMENT
     SET DATA_FORMAT = '^[A-Za-z0-9_-]{1,64}$',
         UPDATE_TIME = SYSDATE,
         UPDATE_BY  = 'P0-2'
   WHERE ELEMENT_CODE IN ('DE-0004', 'DE-0007')
     AND DATA_FORMAT = '64 位标识';
  n := SQL%ROWCOUNT;
  DBMS_OUTPUT.PUT_LINE('标识符类数据元已更新: ' || n || ' 行');

  UPDATE DG_DATA_ELEMENT
     SET DATA_FORMAT = '^[0-9]{4}-(0[1-9]|1[0-2])-(0[1-9]|[12][0-9]|3[01])$',
         UPDATE_TIME = SYSDATE,
         UPDATE_BY  = 'P0-2'
   WHERE ELEMENT_CODE = 'DE-0009'
     AND DATA_FORMAT = 'YYYY-MM-DD';
  n := SQL%ROWCOUNT;
  DBMS_OUTPUT.PUT_LINE('日期类数据元已更新: ' || n || ' 行');

  COMMIT;
END;
/

PROMPT
PROMPT ============================================================
PROMPT  自检：5 个数据元的当前格式
PROMPT ============================================================
SELECT ELEMENT_CODE, CH_NAME, DATA_TYPE, DATA_FORMAT
  FROM DG_DATA_ELEMENT
 WHERE ELEMENT_CODE IN ('DE-0004','DE-0006','DE-0007','DE-0008','DE-0009')
 ORDER BY ELEMENT_CODE;

PROMPT
PROMPT  回滚（按需手工执行）：
PROMPT    UPDATE DG_DATA_ELEMENT SET DATA_FORMAT='64 位标识'
PROMPT     WHERE ELEMENT_CODE IN ('DE-0004','DE-0007');
PROMPT    UPDATE DG_DATA_ELEMENT SET DATA_FORMAT='YYYY-MM-DD'
PROMPT     WHERE ELEMENT_CODE='DE-0009';
PROMPT ============================================================

EXIT
