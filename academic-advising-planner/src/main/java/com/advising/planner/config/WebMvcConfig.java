package com.advising.planner.config;

import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Configures static resource serving for uploaded Advisor CVs and user avatars under /uploads/**,
 * ensuring upload subdirectories exist on application startup.
 */
@Configuration
public class WebMvcConfig implements WebMvcConfigurer {

    private final Path uploadRoot;

    public WebMvcConfig(@Value("${edupath.upload.dir:uploads}") String uploadDir) {
        this.uploadRoot = Paths.get(uploadDir).toAbsolutePath().normalize();
    }

    @PostConstruct
    public void ensureUploadDirectoriesExist() {
        try {
            Files.createDirectories(uploadRoot.resolve("cvs"));
            Files.createDirectories(uploadRoot.resolve("avatars"));
        } catch (IOException ex) {
            throw new IllegalStateException("Could not initialize upload directories under " + uploadRoot, ex);
        }
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        String locationUri = uploadRoot.toUri().toString();
        if (!locationUri.endsWith("/")) {
            locationUri = locationUri + "/";
        }
        registry.addResourceHandler("/uploads/**")
                .addResourceLocations(locationUri);
    }
}
