package avicit.form.resultshare.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * 开放接口配置（result-share.open-api.*）。
 *
 * <p>内网无统一认证中心，故由本服务维护 appKey → secret 的静态白名单。
 * <b>Secret 必须通过环境变量注入</b>，配置文件中只写占位符。</p>
 *
 * <pre>
 * result-share:
 *   open-api:
 *     enabled: true
 *     max-rows: 50000
 *     apps:
 *       - app-key: cps-portal
 *         app-secret: ${OPEN_API_CPS_DEMO_SECRET:}
 *         categories: []            # 空 = 可访问全部类型
 *         rate-limit-per-minute: 60
 * </pre>
 *
 * @author resultshare Team
 * @since 2026-11-03
 */
@Component
@ConfigurationProperties(prefix = "result-share.open-api")
public class OpenApiProperties {

    /** 总开关；关闭后所有 /api/open/** 返回 50002 */
    private boolean enabled = true;

    /** 单次全量返回的行数上限 */
    private int maxRows = 50000;

    /** 已授权应用 */
    private List<App> apps = new ArrayList<App>();

    /**
     * 按 appKey 查找已授权应用。
     *
     * @param appKey 应用标识
     * @return 应用；未配置返回 null
     */
    public App find(String appKey) {
        if (appKey == null || apps == null) {
            return null;
        }
        for (App a : apps) {
            if (appKey.equals(a.getAppKey())) {
                return a;
            }
        }
        return null;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public int getMaxRows() {
        return maxRows;
    }

    public void setMaxRows(int maxRows) {
        this.maxRows = maxRows;
    }

    public List<App> getApps() {
        return apps;
    }

    public void setApps(List<App> apps) {
        this.apps = apps;
    }

    /**
     * 单个授权应用。
     */
    public static class App {

        private String appKey;

        private String appSecret;

        /** 可访问的成果类型编码；空 = 全部 */
        private List<String> categories = new ArrayList<String>();

        /** 每分钟调用上限；<=0 表示不限 */
        private int rateLimitPerMinute = 60;

        /**
         * 是否允许访问指定成果类型。
         *
         * @param categoryCode 类型编码
         * @return 允许返回 true
         */
        public boolean canAccess(String categoryCode) {
            if (categories == null || categories.isEmpty()) {
                return true;
            }
            return categories.contains(categoryCode);
        }

        public String getAppKey() {
            return appKey;
        }

        public void setAppKey(String appKey) {
            this.appKey = appKey;
        }

        public String getAppSecret() {
            return appSecret;
        }

        public void setAppSecret(String appSecret) {
            this.appSecret = appSecret;
        }

        public List<String> getCategories() {
            return categories;
        }

        public void setCategories(List<String> categories) {
            this.categories = categories;
        }

        public int getRateLimitPerMinute() {
            return rateLimitPerMinute;
        }

        public void setRateLimitPerMinute(int rateLimitPerMinute) {
            this.rateLimitPerMinute = rateLimitPerMinute;
        }
    }
}
