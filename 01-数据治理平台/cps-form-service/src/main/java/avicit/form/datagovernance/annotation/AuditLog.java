package avicit.form.datagovernance.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 审计日志注解
 *
 * <p>标注在 Service 层方法上，由 {@link avicit.form.datagovernance.aspect.AuditLogAspect}
 * 切面拦截，自动将操作类型、用户、表名、IP、成功/失败等信息写入 DATA_ACCESS_AUDIT_LOG 表。</p>
 *
 * <p>使用示例：</p>
 * <pre>{@code
 * @AuditLog(operationType = "UPDATE", tableName = "", detail = "确认扫描结果")
 * public void confirmResult(Long id, String confirmStatus, ...) { ... }
 * }</pre>
 *
 * @author datagovernance Team
 * @since 2026-07-28
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface AuditLog {

    /**
     * 操作类型（QUERY / INSERT / UPDATE / DELETE / EXPORT 等）
     */
    String operationType();

    /**
     * 操作涉及的表名，默认空字符串（适用于不针对单一表的操作）
     */
    String tableName() default "";

    /**
     * 操作描述，默认空字符串
     */
    String detail() default "";
}
