package comercio.ecomercio.config;

import java.nio.file.Path;
import java.nio.file.Paths;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        Path uploadDir = Paths.get("uploads", "productos").toAbsolutePath().normalize();
        String uploadLocation = uploadDir.toUri().toString();

        registry.addResourceHandler("/uploads/productos/**")
                .addResourceLocations(uploadLocation);
    }
}
