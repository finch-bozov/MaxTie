package com.maxtie.config;

import com.maxtie.enums.EventStatus;
import com.maxtie.enums.MatchType;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.format.FormatterRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.nio.file.Paths;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    @Value("${app.upload.dir}")
    private String uploadDir;

    @Value("${app.upload.public-path}")
    private String publicPath;

    @Override
    public void addFormatters(FormatterRegistry registry) {
        registry.addConverter(String.class, EventStatus.class, EventStatus::fromValue);
        registry.addConverter(String.class, MatchType.class, MatchType::fromValue);
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        // Serve uploaded files from the configured directory under the public path.
        String location = Paths.get(uploadDir).toAbsolutePath().toUri().toString();
        registry.addResourceHandler(publicPath + "**")
            .addResourceLocations(location);
    }
}
