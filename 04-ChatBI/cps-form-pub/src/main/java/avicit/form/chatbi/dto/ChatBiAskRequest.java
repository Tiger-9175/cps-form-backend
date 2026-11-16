package avicit.form.chatbi.dto;

import java.io.Serializable;

/** 问数请求：身份一律取请求头，不再由请求体上报。 */
public class ChatBiAskRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    private String question;
    private String sessionId;
    /** 是否把本次问题作为新用户消息落库；重新生成时为 false（保留原用户问题）。 */
    private Boolean appendUser;

    public String getQuestion() { return question; }
    public void setQuestion(String question) { this.question = question; }

    public String getSessionId() { return sessionId; }
    public void setSessionId(String sessionId) { this.sessionId = sessionId; }

    public Boolean getAppendUser() { return appendUser; }
    public void setAppendUser(Boolean appendUser) { this.appendUser = appendUser; }

    public boolean isAppendUser() { return appendUser == null || appendUser; }
}
