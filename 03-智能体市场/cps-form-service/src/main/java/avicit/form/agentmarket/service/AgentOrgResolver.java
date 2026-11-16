package avicit.form.agentmarket.service;

import avicit.platform6.api.system.SysUserClient;
import avicit.platform6.api.sysuser.dto.SysUser;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.concurrent.ConcurrentHashMap;

/**
 * 用户 → 单位（部门）解析器。
 *
 * <p>用途：调用日志埋点时把单位「快照」下来（{@code DEPT_ID / DEPT_NAME / UNIT_CODE}），
 * 看板统计只查日志表，不回查平台库 —— 既避免统计 SQL 关联平台表，也保证人员调岗后
 * 历史数据口径不漂移。</p>
 *
 * <p>容错：平台接口不可用或查不到人时返回空值，埋点写入 null，
 * 看板会把这些行归入「未识别单位」，绝不因为统计维度拖垮对话主流程。</p>
 *
 * @author agentmarket Team
 * @since 2026-11-04
 */
@Service("agentMarketOrgResolver")
public class AgentOrgResolver {

    private static final Logger log = LoggerFactory.getLogger(AgentOrgResolver.class);

    /** 缓存有效期：10 分钟（与权限缓存一致） */
    private static final long TTL_MILLIS = 10L * 60 * 1000;

    /** 平台用户服务：允许缺失（单体部署或平台未启动时降级） */
    @Autowired(required = false)
    private SysUserClient sysUserClient;

    private final ConcurrentHashMap<String, CachedOrg> cache = new ConcurrentHashMap<>();

    /**
     * 解析用户所属单位。
     *
     * @param userId 用户 ID（可为空）
     * @return 单位信息，解析不到时返回 {@link OrgInfo#EMPTY}（字段均为 null）
     */
    public OrgInfo resolve(String userId) {
        if (userId == null || userId.trim().isEmpty()) {
            return OrgInfo.EMPTY;
        }
        String uid = userId.trim();
        CachedOrg cached = cache.get(uid);
        if (cached != null && !cached.expired()) {
            return cached.info;
        }

        OrgInfo info = OrgInfo.EMPTY;
        try {
            if (sysUserClient != null) {
                SysUser user = sysUserClient.getSysUserById(uid);
                if (user != null) {
                    info = new OrgInfo(user.getDeptId(), user.getDeptName(), user.getUnitCode(), user.getName());
                }
            }
        } catch (Exception e) {
            // 平台不可用时不能影响对话：只告警，按未识别单位处理
            log.warn("[agent-market] 单位解析失败，按未识别处理：userId={}", uid, e);
        }
        cache.put(uid, new CachedOrg(info));
        return info;
    }

    /** 仅取单位 ID（权限判定用） */
    public String deptIdOf(String userId) {
        return resolve(userId).getDeptId();
    }

    /**
     * 取用户显示名（发布人、评价人等场景）。
     *
     * <p>内网部署时前端经常拿不到姓名（SDK 只回用户 ID），请求头里没有 X-User-Name，
     * 此时必须由服务端按 ID 反查平台用户表，否则「发布人」列会空白或显示成 ID。</p>
     *
     * @param userId 用户 ID
     * @return 姓名；解析不到返回 null（调用方自行兜底）
     */
    public String displayNameOf(String userId) {
        return resolve(userId).getUserName();
    }

    /** 立即失效某个用户的缓存（调岗后手动刷新时调用） */
    public void evict(String userId) {
        if (userId != null) {
            cache.remove(userId.trim());
        }
    }

    /** 单位信息（不可变） */
    public static final class OrgInfo {

        public static final OrgInfo EMPTY = new OrgInfo(null, null, null, null);

        private final String deptId;
        private final String deptName;
        private final String unitCode;
        private final String userName;

        public OrgInfo(String deptId, String deptName, String unitCode) {
            this(deptId, deptName, unitCode, null);
        }

        public OrgInfo(String deptId, String deptName, String unitCode, String userName) {
            this.deptId = deptId;
            this.deptName = deptName;
            this.unitCode = unitCode;
            this.userName = userName;
        }

        public String getDeptId() { return deptId; }
        public String getDeptName() { return deptName; }
        public String getUnitCode() { return unitCode; }
        public String getUserName() { return userName; }
    }

    private static final class CachedOrg {
        private final OrgInfo info;
        private final long expireAt;

        private CachedOrg(OrgInfo info) {
            this.info = info;
            this.expireAt = System.currentTimeMillis() + TTL_MILLIS;
        }

        private boolean expired() {
            return System.currentTimeMillis() > expireAt;
        }
    }
}
