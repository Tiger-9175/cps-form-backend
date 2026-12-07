package avicit.form.agentmarket.supermarket.dto;

/**
 * 启动请求：只接受 code，身份一律取服务端上下文，不接受前端传登录名。
 */
public class AgentLaunchRequest {

    private String code;

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }
}
