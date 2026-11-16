package avicit.form.chatbi.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.util.concurrent.ThreadPoolExecutor;

/** SSE 专用线程池：与 Tomcat 线程隔离，队列满时回退调用线程。 */
@Configuration
public class ChatBiSseExecutorConfig {

    @Bean(name = "chatBiSseExecutor", destroyMethod = "shutdown")
    public ThreadPoolTaskExecutor chatBiSseExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(4);
        executor.setMaxPoolSize(16);
        executor.setQueueCapacity(64);
        executor.setKeepAliveSeconds(60);
        executor.setThreadNamePrefix("chatbi-sse-");
        executor.setRejectedExecutionHandler(new ThreadPoolExecutor.CallerRunsPolicy());
        executor.initialize();
        return executor;
    }
}
