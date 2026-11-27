package avicit.form.annotation.service;

import com.baomidou.dynamic.datasource.annotation.DS;

import avicit.form.annotation.common.RequestContext;
import avicit.form.annotation.dao.LogDao;
import avicit.form.annotation.entity.AnOperationLog;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import javax.servlet.http.HttpServletRequest;

/**
 * 操作日志：管理端关键动作留痕。日志失败不影响主流程。
 */
@DS("lcqd")
@Service("anlogService")
public class LogService {

    private static final Logger log = LoggerFactory.getLogger(LogService.class);

    @Autowired
    private LogDao logDao;

    public void record(String module, String action, String bizType, Long bizId, String detail) {
        try {
            AnOperationLog entity = new AnOperationLog();
            entity.setUserId(RequestContext.currentOperator());
            entity.setUserName(RequestContext.currentOperatorName());
            entity.setModule(module);
            entity.setAction(action);
            entity.setBizType(bizType);
            entity.setBizId(bizId);
            entity.setDetail(detail != null && detail.length() > 2000 ? detail.substring(0, 2000) : detail);
            entity.setIp(clientIp());
            logDao.insert(entity);
        } catch (Exception e) {
            log.warn("操作日志写入失败: {}", e.getMessage());
        }
    }

    private String clientIp() {
        try {
            ServletRequestAttributes attrs =
                    (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
            if (attrs == null) {
                return null;
            }
            HttpServletRequest request = attrs.getRequest();
            String ip = request.getHeader("X-Forwarded-For");
            if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
                ip = request.getRemoteAddr();
            }
            if (ip != null && ip.contains(",")) {
                ip = ip.split(",")[0].trim();
            }
            return ip;
        } catch (Exception e) {
            return null;
        }
    }
}
