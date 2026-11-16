package avicit.form.datagovernance.config;

import avicit.form.datagovernance.common.PageQuery;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.lang.reflect.Method;
import java.util.Map;

/**
 * 分页参数上限拦截器（AOP）。
 *
 * <p>对所有 Controller 层带 pageSize 参数的方法进行拦截，
 * 强制限制 pageSize 最大值，防止客户端传入超大值导致数据库压力。</p>
 *
 * <p>默认上限为 200，可通过 {@code datagov.page.max-size} 配置项调整。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-25
 */
@Aspect
@Component("dgPageSizeLimitAspect")
public class PageSizeLimitAspect {

    private static final Logger log = LoggerFactory.getLogger(PageSizeLimitAspect.class);

    /**
     * pageSize 上限（2026-11-13 从硬编码 200 改为可配置，默认提到 1000）。
     *
     * <p>原实现硬编码 200，注释却写"可通过 datagov.page.max-size 调整"——配置项从未生效。
     * 资产目录（AssetCatalogView）是前端本地筛选 + 本地分页，一次要拉全量；
     * P0 同步后资产从 0 涨到 616 条，被这个 200 截断，导致第 201 条之后永远看不到。</p>
     *
     * <p>调到 1000 仍保留防超大值能力（拦截 10 万这类恶意请求），
     * 若后续资产超过 1000，应把资产目录改为服务端分页，而不是继续放大上限。</p>
     */
    @org.springframework.beans.factory.annotation.Value("${datagov.page.max-size:1000}")
    private int maxPageSize = 1000;

    /**
     * 拦截所有 Controller 的 public 方法中 pageSize 参数。
     * 当 pageSize > 200 时强制截断。
     */
    @Around("execution(public * avicit.form.datagovernance.rest.*Controller.*(..))")
    public Object enforcePageSizeLimit(ProceedingJoinPoint joinPoint) throws Throwable {
        Object[] args = joinPoint.getArgs();
        boolean modified = false;

        for (int i = 0; i < args.length; i++) {
            if (args[i] instanceof Integer) {
                int val = (Integer) args[i];
                String paramName = getParameterName(joinPoint, i);
                if ("pageSize".equals(paramName) && val > maxPageSize) {
                    log.warn("分页参数 pageSize={} 超过上限 {}，已截断 — {}.{}",
                            val, maxPageSize,
                            joinPoint.getTarget().getClass().getSimpleName(),
                            joinPoint.getSignature().getName());
                    args[i] = maxPageSize;
                    modified = true;
                }
            }
            // 也处理 Map<String, Object> 中的 pageSize
            if (args[i] instanceof Map) {
                @SuppressWarnings("unchecked")
                Map<String, Object> map = (Map<String, Object>) args[i];
                Object psObj = map.get("pageSize");
                if (psObj instanceof Integer) {
                    int ps = (Integer) psObj;
                    if (ps > maxPageSize) {
                        map.put("pageSize", maxPageSize);
                        log.warn("Map 参数中 pageSize={} 超过上限，已截断", ps);
                        modified = true;
                    }
                }
            }
            // 处理 PageQuery 对象
            if (args[i] instanceof PageQuery) {
                PageQuery pq = (PageQuery) args[i];
                if (pq.getPageSize() > maxPageSize) {
                    pq.setPageSize(maxPageSize);
                    log.warn("PageQuery.pageSize 超过上限，已截断");
                    modified = true;
                }
            }
            // 处理其他 DTO 对象（通过反射扫描 pageSize 属性）
            if (args[i] != null && !(args[i] instanceof Integer)
                    && !(args[i] instanceof String) && !(args[i] instanceof Map)
                    && !(args[i] instanceof PageQuery)) {
                try {
                    Method getter = args[i].getClass().getMethod("getPageSize");
                    Method setter = args[i].getClass().getMethod("setPageSize", int.class);
                    Object val = getter.invoke(args[i]);
                    if (val instanceof Integer && (Integer) val > maxPageSize) {
                        setter.invoke(args[i], maxPageSize);
                        log.warn("DTO [{}].pageSize={} 超过上限 {}，已截断",
                                args[i].getClass().getSimpleName(), val, maxPageSize);
                        modified = true;
                    }
                } catch (NoSuchMethodException ignored) {
                    // DTO 没有 pageSize 属性，跳过
                }
            }
        }

        return joinPoint.proceed(modified ? args : joinPoint.getArgs());
    }

    /**
     * 获取方法参数名。
     *
     * <p>★ 2026-10 修复：原实现用 {@code args[i].getClass()} 得到的是**装箱后的 {@code Integer}**，
     * 拿它去 {@code getMethod(name, types)} 反查时，形参声明却是 **{@code int}** ⇒ 必然抛
     * {@code NoSuchMethodException}（被吞掉）⇒ 返回空串 ⇒ {@code "pageSize".equals(paramName)}
     * 永不成立 ⇒ **服务端 pageSize 上限兜底形同虚设**。</p>
     *
     * <p>现改为按「方法名 + 形参个数」定位候选方法，再读 {@code Parameter#getName()}
     * （依赖编译期 debug 信息 {@code -g}，Maven 默认开启），彻底摆脱对装箱类型的依赖。</p>
     *
     * @param joinPoint 连接点
     * @param index     参数下标
     * @return 参数名；取不到时返回空串（此时不做截断，行为与修复前一致，不会误伤）
     */
    private String getParameterName(ProceedingJoinPoint joinPoint, int index) {
        String methodName = joinPoint.getSignature().getName();
        Object[] args = joinPoint.getArgs();
        for (Method m : joinPoint.getTarget().getClass().getMethods()) {
            if (!m.getName().equals(methodName) || m.getParameterTypes().length != args.length) {
                continue;
            }
            java.lang.reflect.Parameter[] parameters = m.getParameters();
            if (index < parameters.length) {
                String paramName = parameters[index].getName();
                if (paramName != null && !paramName.isEmpty()) {
                    return paramName;
                }
            }
        }
        return "";
    }
}
