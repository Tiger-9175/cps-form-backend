package avicit.form.dataproduct.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.io.File;
import java.nio.file.Paths;

/**
 * 数据标注平台 V2 附件静态映射。
 */
@Configuration
public class DpWebConfig implements WebMvcConfigurer {

    private static final Logger log = LoggerFactory.getLogger(DpWebConfig.class);

    @Value("${dataproduct.file-dir:./data/dp-files}")
    private String fileDir;

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        File dir = new File(fileDir);
        if (!dir.exists() && !dir.mkdirs()) {
            log.warn("DP 附件目录创建失败，请检查权限: {}", dir.getAbsolutePath());
        }
        String location = Paths.get(fileDir).toAbsolutePath().toUri().toString();
        if (!location.endsWith("/")) {
            location = location + "/";
        }
        log.info("DP 附件映射 /dp-files/** -> {}", location);
        registry.addResourceHandler("/dp-files/**")
                .addResourceLocations(location)
                .setCachePeriod(3600);
    }
}
