package avicit.form.chatbi.common;

import java.io.Serializable;

/**
 * 当前登录用户（来自请求头，非权限对象）。
 *
 * <p>由 ChatBiUserContext 从 X-User-Id / X-User-Name / X-Dept-Id 解析，
 * 审计落库与看板归属统一使用它，禁止前端在请求体里自报身份。</p>
 */
public class ChatBiUser implements Serializable {

    private static final long serialVersionUID = 1L;

    private String userId;
    private String userName;
    private String deptId;
    private String clientIp;

    public ChatBiUser() {
    }

    public ChatBiUser(String userId, String userName, String deptId, String clientIp) {
        this.userId = userId;
        this.userName = userName;
        this.deptId = deptId;
        this.clientIp = clientIp;
    }

    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    public String getUserName() {
        return userName;
    }

    public void setUserName(String userName) {
        this.userName = userName;
    }

    public String getDeptId() {
        return deptId;
    }

    public void setDeptId(String deptId) {
        this.deptId = deptId;
    }

    public String getClientIp() {
        return clientIp;
    }

    public void setClientIp(String clientIp) {
        this.clientIp = clientIp;
    }
}
