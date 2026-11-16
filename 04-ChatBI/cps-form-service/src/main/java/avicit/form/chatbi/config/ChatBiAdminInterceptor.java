package avicit.form.chatbi.config;

import avicit.form.chatbi.common.ChatBiException;
import avicit.form.chatbi.common.ChatBiUser;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

/** 管理类写接口至少要求登录；配置 admin.users 后要求管理员名单。 */
@Component
public class ChatBiAdminInterceptor implements HandlerInterceptor {

    private final ChatBiProperties props;

    public ChatBiAdminInterceptor(ChatBiProperties props) {
        this.props = props;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        String method = request.getMethod();
        if ("GET".equalsIgnoreCase(method) || "HEAD".equalsIgnoreCase(method)
                || "OPTIONS".equalsIgnoreCase(method)) {
            return true;
        }
        String path = request.getRequestURI();
        if (!isManagementPath(path)) {
            return true;
        }
        ChatBiUser user = ChatBiUserContext.require(request);
        String admins = props.getAdmin() == null ? null : props.getAdmin().getUsers();
        if (admins == null || admins.trim().isEmpty()) {
            return true;
        }
        for (String item : admins.split(",")) {
            if (item.trim().equalsIgnoreCase(user.getUserId())) {
                return true;
            }
        }
        throw new ChatBiException("无管理权限，请联系管理员");
    }

    private static boolean isManagementPath(String path) {
        if (path == null) {
            return false;
        }
        return path.startsWith("/api/form/chatbi-metric")
                || path.startsWith("/api/form/chatbi-setting")
                || path.startsWith("/api/form/chatbi-conversation/feedback/golden-cases");
    }
}
