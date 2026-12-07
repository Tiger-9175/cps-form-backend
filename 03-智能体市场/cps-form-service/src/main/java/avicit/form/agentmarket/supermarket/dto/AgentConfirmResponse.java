package avicit.form.agentmarket.supermarket.dto;

/**
 * 确认结果：action=post 表示门户需以顶层表单把 ticket 提交到 url（IdP 的 /sso/redeem）。
 */
public class AgentConfirmResponse {

    public static final String ACTION_POST = "post";

    private String action;
    private String url;
    private String ticket;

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

    public String getTicket() {
        return ticket;
    }

    public void setTicket(String ticket) {
        this.ticket = ticket;
    }
}
