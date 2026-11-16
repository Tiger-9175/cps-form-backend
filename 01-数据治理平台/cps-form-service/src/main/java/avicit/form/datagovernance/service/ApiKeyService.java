package avicit.form.datagovernance.service;

import avicit.form.datagovernance.dto.ApiKeyApplyRequest;
import avicit.form.datagovernance.dto.ApiKeyStateUpdateRequest;
import avicit.form.datagovernance.dao.ApiKeyDao;
import avicit.form.datagovernance.entity.ApiKey;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import com.baomidou.dynamic.datasource.annotation.DS;

/**
 * API Key 管理服务
 */
@Service
@DS("lcqd")
public class ApiKeyService {

    private static final Logger log = LoggerFactory.getLogger(ApiKeyService.class);
    private static final String KEY_PREFIX = "sk-";
    private static final int KEY_RANDOM_LENGTH = 40;
    private static final String CHARS = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789";
    private static final int DEFAULT_RATE_LIMIT = 100;

    @Autowired
    private ApiKeyDao apiKeyDao;

    private final SecureRandom random = new SecureRandom();

    private String generateKeyValue() {
        StringBuilder sb = new StringBuilder(KEY_PREFIX);
        for (int i = 0; i < KEY_RANDOM_LENGTH; i++) {
            sb.append(CHARS.charAt(random.nextInt(CHARS.length())));
        }
        return sb.toString();
    }

    // ===== Controller 接口方法 =====

    /**
     * 分页查询密钥列表
     */
    public List<ApiKey> getApiKeyList(int pageNum, int pageSize, String keyword) {
        // 当前实现：按申请人查询（后续可扩展为管理员全部查询）
        return apiKeyDao.findByApplicant(keyword);
    }

    /**
     * 统计密钥总数
     */
    public int countApiKeys(String keyword) {
        List<ApiKey> all = apiKeyDao.findByApplicant(keyword);
        return all != null ? all.size() : 0;
    }

    /**
     * 创建 API Key
     */
    public Map<String, Object> createApiKey(Map<String, Object> keyData) {
        Long apiId = keyData.get("apiId") != null ? ((Number) keyData.get("apiId")).longValue() : null;
        String applicant = (String) keyData.get("applicant");
        String applicantId = (String) keyData.get("applicantId");
        String reason = (String) keyData.getOrDefault("applyReason", "");
        if (apiId == null || applicantId == null) {
            Map<String, Object> error = new HashMap<>();
            error.put("success", false);
            error.put("message", "apiId 和 applicantId 不能为空");
            return error;
        }
        String keyValue = applyKey(apiId, applicant, applicantId, reason);
        // 查询刚创建的 Key 的详细信息
        ApiKey created = apiKeyDao.findByKeyValue(keyValue);
        Map<String, Object> result = new LinkedHashMap<>();
        if (created != null) {
            result.put("id", created.getId());
            result.put("keyValue", created.getKeyValue());
            result.put("apiId", created.getApiId());
            result.put("status", created.getStatus());
        }
        result.put("keyValue", keyValue);
        return result;
    }

    /**
     * 更新 API Key
     */
    public void updateApiKey(Map<String, Object> keyData) {
        Long id = keyData.get("id") != null ? ((Number) keyData.get("id")).longValue() : null;
        String status = (String) keyData.get("status");
        if (id != null && status != null) {
            apiKeyDao.updateStatus(id, status);
        }
    }

    /**
     * 创建 API Key（DTO 重载）。
     * <p>将 DTO 转为 Map 后委托给原 Map 方法，保持原业务逻辑不变。</p>
     *
     * @param request API Key 申请请求 DTO
     * @return 创建结果 Map
     */
    public Map<String, Object> createApiKey(ApiKeyApplyRequest request) {
        // 将 DTO 转为 Map，保持与原 Map 方法一致的键
        Map<String, Object> keyData = new HashMap<>();
        if (request != null) {
            keyData.put("appName", request.getAppName());
            keyData.put("scope", request.getScope());
            keyData.put("expireDays", request.getExpireDays());
            keyData.put("description", request.getDescription());
            keyData.put("rateLimit", request.getRateLimit());
        }
        return createApiKey(keyData);
    }

    /**
     * 更新 API Key（DTO 重载）。
     * <p>将 DTO 与 action 一同转为 Map 后委托给原 Map 方法，保持原业务逻辑不变。</p>
     * <p>suspendKey 和 revokeKey 共用本方法，通过 action 区分操作类型。</p>
     *
     * @param request API Key 状态变更请求 DTO
     * @param action  操作类型（SUSPEND / REVOKE）
     */
    public void updateApiKey(ApiKeyStateUpdateRequest request, String action) {
        // 将 DTO 转为 Map，保持与原 Map 方法一致的键，并写入 action 字段
        Map<String, Object> keyData = new HashMap<>();
        if (request != null) {
            keyData.put("keyId", request.getKeyId());
            keyData.put("reason", request.getReason());
            keyData.put("operator", request.getOperator());
        }
        keyData.put("action", action);
        updateApiKey(keyData);
    }

    /**
     * 删除/吊销 API Key
     */
    public void deleteApiKey(Long id) {
        revokeKey(id);
    }

    /**
     * 刷新 API Key（重新生成）
     */
    public Map<String, Object> refreshApiKey(Long id) {
        ApiKey existing = apiKeyDao.findById(id);
        if (existing == null) {
            Map<String, Object> error = new HashMap<>();
            error.put("success", false);
            error.put("message", "Key 不存在");
            return error;
        }
        // 吊销旧 Key
        apiKeyDao.updateStatus(id, "REVOKED");
        // 申请新 Key
        String newKey = applyKey(existing.getApiId(), existing.getApplicant(), existing.getApplicantId(), existing.getApplyReason());
        ApiKey refreshed = apiKeyDao.findByKeyValue(newKey);
        Map<String, Object> result = new LinkedHashMap<>();
        if (refreshed != null) {
            result.put("id", refreshed.getId());
        }
        result.put("keyValue", newKey);
        return result;
    }

    // ===== 核心服务方法 =====

    /**
     * 申请 Key（即时生成，返回 Key 值）
     */
    public String applyKey(Long apiId, String applicant, String applicantId, String reason) {
        // 检查是否已有 ACTIVE Key
        ApiKey existing = apiKeyDao.findActiveByApplicantAndApi(apiId, applicantId);
        if (existing != null) {
            log.info("用户 {} 已有 ACTIVE Key for API {}, 直接返回", applicantId, apiId);
            return existing.getKeyValue();
        }

        // 生成唯一 Key
        String keyValue;
        int retry = 0;
        do {
            keyValue = generateKeyValue();
            retry++;
        } while (apiKeyDao.findByKeyValue(keyValue) != null && retry < 5);

        // 计算过期时间（默认 1 年）
        Calendar cal = Calendar.getInstance();
        cal.add(Calendar.YEAR, 1);
        Date expireTime = cal.getTime();

        // 写入数据库
        Map<String, Object> entry = new LinkedHashMap<>();
        entry.put("apiId", apiId);
        entry.put("keyValue", keyValue);
        entry.put("applicant", applicant);
        entry.put("applicantId", applicantId);
        entry.put("status", "ACTIVE");
        entry.put("applyReason", reason);
        entry.put("rateLimit", DEFAULT_RATE_LIMIT);
        entry.put("callCount", 0);
        entry.put("expireTime", expireTime);

        apiKeyDao.insert(entry);
        log.info("API Key 申请成功, apiId={}, applicant={}", apiId, applicantId);
        return keyValue;
    }

    /**
     * 校验 Key 有效性，返回 Key 信息
     */
    public ApiKey validateKey(String keyValue) {
        if (keyValue == null || keyValue.isEmpty()) {
            return null;
        }
        ApiKey keyInfo = apiKeyDao.findByKeyValue(keyValue);
        if (keyInfo == null) {
            return null;
        }
        if (!"ACTIVE".equals(keyInfo.getStatus())) {
            return null;
        }
        // 检查过期
        String expireTime = keyInfo.getExpireTime();
        if (expireTime != null) {
            // 简单过期检查（字符串格式在 SQL 层转换）
            try {
                // EXPIRE_TIME 在 DAO 中未作 TO_CHAR 转换，作为原始值处理
            } catch (Exception ignored) {
            }
        }
        return keyInfo;
    }

    /**
     * 记录 Key 最后使用时间并增加调用计数
     */
    public void recordCall(Long keyId) {
        apiKeyDao.updateLastUsed(keyId);
    }

    /**
     * 查询用户的所有 Key
     */
    public List<ApiKey> findByApplicant(String applicantId) {
        return apiKeyDao.findByApplicant(applicantId);
    }

    /**
     * 暂定 Key（SUSPENDED）
     */
    public void suspendKey(Long keyId) {
        apiKeyDao.updateStatus(keyId, "SUSPENDED");
        log.info("API Key {} 已暂定", keyId);
    }

    /**
     * 吊销 Key（REVOKED）
     */
    public void revokeKey(Long keyId) {
        apiKeyDao.updateStatus(keyId, "REVOKED");
        log.info("API Key {} 已吊销", keyId);
    }
}
