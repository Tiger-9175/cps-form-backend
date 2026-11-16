package avicit.form.datagovernance.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.aop.interceptor.AsyncUncaughtExceptionHandler;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.AsyncConfigurer;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.lang.reflect.Method;
import java.util.concurrent.Executor;
import java.util.concurrent.RejectedExecutionHandler;
import java.util.concurrent.ThreadPoolExecutor;

/**
 * 异步任务线程池配置
 *
 * <p>为应用的 @Async 注解提供自定义线程池，避免 Spring 默认的
 * SimpleAsyncTaskExecutor（每任务创建新线程，高并发下 OOM 风险）。</p>
 *
 * <p>提供两个线程池：</p>
 * <ul>
 *   <li><b>taskExecutor</b> — 通用异步任务（质量检查、分类扫描、文档解析等）</li>
 *   <li><b>apiLogExecutor</b> — API 调用日志异步记录（低优先级、高吞吐）</li>
 * </ul>
 *
 * @author OracleTrac Team
 * @since V3.9.3
 */
@Configuration
@EnableAsync
public class AsyncConfig implements AsyncConfigurer {

    private static final Logger log = LoggerFactory.getLogger(AsyncConfig.class);

    // ==================== 通用异步任务线程池 ====================

    /**
     * 通用异步任务线程池（@Async 默认使用）
     *
     * <p>适用场景：质量检查执行、分类分级扫描、文档解析、Schema 监控等</p>
     *
     * @return 线程池执行器
     */
    @Bean(name = "taskExecutor")
    @Override
    public Executor getAsyncExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        // 核心线程数：CPU 核数
        executor.setCorePoolSize(Runtime.getRuntime().availableProcessors());
        // 最大线程数：核心 * 2
        executor.setMaxPoolSize(Runtime.getRuntime().availableProcessors() * 2);
        // 队列容量：阻塞队列满后触发最大线程数扩展
        int queueCapacity = 200;
        executor.setQueueCapacity(queueCapacity);
        // 线程名前缀（方便日志追踪）
        executor.setThreadNamePrefix("async-task-");
        // 拒绝策略：调用者线程执行（防止任务丢失）
        executor.setRejectedExecutionHandler(new ThreadPoolExecutor.CallerRunsPolicy());
        // 线程空闲时间（秒），超过核心数的线程在空闲后回收
        executor.setKeepAliveSeconds(60);
        // 允许核心线程超时（长时间无任务时释放资源）
        executor.setAllowCoreThreadTimeOut(true);
        // 等待任务完成后再关闭（优雅停机）
        executor.setWaitForTasksToCompleteOnShutdown(true);
        // 最大等待时间（秒）
        executor.setAwaitTerminationSeconds(30);
        executor.initialize();
        log.info("[AsyncConfig] 通用异步线程池已初始化: core={}, max={}, queue={}",
                executor.getCorePoolSize(), executor.getMaxPoolSize(), queueCapacity);
        return executor;
    }

    // ==================== API 日志专用线程池 ====================

    /**
     * API 调用日志异步记录线程池（低优先级、高吞吐、大队列）
     *
     * <p>使用方式：{@code @Async("apiLogExecutor")}</p>
     * <p>适用场景：API 调用日志写入、审计日志写入等 IO 密集型低优先级任务</p>
     *
     * @return 线程池执行器
     */
    @Bean(name = "apiLogExecutor")
    public Executor apiLogExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        // 核心线程数：2（日志写入非关键路径，少量线程即可）
        executor.setCorePoolSize(2);
        // 最大线程数：8
        executor.setMaxPoolSize(8);
        // 队列容量：2000（日志允许积压）
        int queueCapacity = 2000;
        executor.setQueueCapacity(queueCapacity);
        // 线程名前缀
        executor.setThreadNamePrefix("api-log-");
        // 拒绝策略：调用者线程执行（日志不丢弃）
        executor.setRejectedExecutionHandler(new ThreadPoolExecutor.CallerRunsPolicy());
        executor.setKeepAliveSeconds(60);
        executor.setAllowCoreThreadTimeOut(true);
        executor.setWaitForTasksToCompleteOnShutdown(true);
        executor.setAwaitTerminationSeconds(30);
        executor.initialize();
        log.info("[AsyncConfig] API日志线程池已初始化: core={}, max={}, queue={}",
                executor.getCorePoolSize(), executor.getMaxPoolSize(), queueCapacity);
        return executor;
    }

    // ==================== 异常处理 ====================

    /**
     * @Async 方法抛出未捕获异常时的处理器
     */
    @Override
    public AsyncUncaughtExceptionHandler getAsyncUncaughtExceptionHandler() {
        return new AsyncUncaughtExceptionHandler() {
            @Override
            public void handleUncaughtException(Throwable ex, Method method, Object... params) {
                log.error("[AsyncConfig] 异步任务异常: method={}, params={}",
                        method.getName(), params.length, ex);
            }
        };
    }
}
