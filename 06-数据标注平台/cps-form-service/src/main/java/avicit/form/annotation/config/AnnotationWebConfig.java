package avicit.form.annotation.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.io.File;
import java.nio.file.Paths;

/**
 * 标注协作附件静态映射。
 *
 * <p>并入宿主后只保留 /an-files/** 映射，不再注册 CORS（门户与后端同源，且宿主已有统一跨域策略）。</p>
 */
@Configuration
public class AnnotationWebConfig implements WebMvcConfigurer {

    private static final Logger log = LoggerFactory.getLogger(AnnotationWebConfig.class);

    @Value("${annotation.file-dir:./data/annotation-files}")
    private String fileDir;

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        File dir = new File(fileDir);
        if (!dir.exists() && !dir.mkdirs()) {
            log.warn("附件目录创建失败，请检查权限: {}", dir.getAbsolutePath());
        }
        String location = Paths.get(fileDir).toAbsolutePath().toUri().toString();
        if (!location.endsWith("/")) {
            location = location + "/";
        }
        log.info("标注协作附件映射 /an-files/** -> {}", location);
        registry.addResourceHandler("/an-files/**")
                .addResourceLocations(location)
                .setCachePeriod(3600);
    }
}
