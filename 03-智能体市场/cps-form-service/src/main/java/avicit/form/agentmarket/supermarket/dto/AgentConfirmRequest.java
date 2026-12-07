package avicit.form.agentmarket.supermarket.dto;

/**
 * 门户回跳页提交的确认请求：launchId 与服务端事务比对，state 与前端保存的值比对，
 * challenge 由 IdP 在 /sso/begin 时生成、原样带回，最终由 IdP 校验。
 */
public class AgentConfirmRequest {

    private String launchId;
    private String state;
    private String challenge;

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

    public String getChallenge() {
        return challenge;
    }

    public void setChallenge(String challenge) {
        this.challenge = challenge;
    }
}
