-- LCQD。只查本包的十个编码。和 02 在同一窗口执行，核对后再提交。
SELECT AGENT_CODE, AGENT_NAME, STATUS, AGENT_URL, MARKET_CLIENT_ID
FROM LCQD.DG_AGENT
WHERE ACCESS_MODE = 'MARKET_TOOL'
  AND AGENT_CODE IN ('presenton', 'comfyui', 'mineru', 'openwebui', 'doc-translator', 'file-audit', 'cf-tts', 'cf-image', 'weknora', 'koma')
ORDER BY AGENT_CODE;

-- 全新导入应为 PUBLISHED 8 条、OFFLINE 2 条。现场改过上下架状态时按实际值核对。
SELECT STATUS, COUNT(*) AS APP_COUNT
FROM LCQD.DG_AGENT
WHERE ACCESS_MODE = 'MARKET_TOOL'
  AND AGENT_CODE IN ('presenton', 'comfyui', 'mineru', 'openwebui', 'doc-translator', 'file-audit', 'cf-tts', 'cf-image', 'weknora', 'koma')
GROUP BY STATUS;

-- 目录编码重复检查，正常应无记录。
SELECT AGENT_CODE, COUNT(*) AS DUPLICATE_COUNT
FROM LCQD.DG_AGENT
GROUP BY AGENT_CODE
HAVING COUNT(*) > 1;
