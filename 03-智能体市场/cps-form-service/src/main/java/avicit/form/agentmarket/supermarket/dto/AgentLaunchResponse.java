package avicit.form.agentmarket.supermarket.dto;

/**
 * 启动结果。
 *
 * <p>action=open：直接打开 url（共享工具或普通登录）。
 * <p>action=begin：把浏览器送到 url（IdP 的 /sso/begin），并记下 launchId/state 备用。
 */
public class AgentLaunchResponse {

    public static final String ACTION_OPEN = "open";
    public static final String ACTION_BEGIN = "begin";

    private String action;
    private String url;
    private String launchId;
    private String state;
    private String clientId;

    public String getAction() {
        return action;
    }

    public void setAction(String action) {
        this.action = action;
    }

    public String getUrl() {
        return url;
    }

    public void setUrl(String url) {
        this.url = url;
    }

    public String getLaunchId() {
        return launchId;
    }

    public void setLaunchId(String launchId) {
        this.launchId = launchId;
    }

    public String getState() {
        return state;
    }

    public void setState(String state) {
        this.state = state;
    }

    public String getClientId() {
        return clientId;
    }

    public void setClientId(String clientId) {
        this.clientId = clientId;
    }
}
