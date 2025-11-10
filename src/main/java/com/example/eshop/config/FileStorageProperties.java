package com.example.eshop.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConfigurationProperties(prefix = "file")
@Data
public class FileStorageProperties {

    private String uploadDir;
    private String imagesDir;
    private String modelsDir;
    private String allowedImageExtensions;
    private String allowedModelExtensions;

}
