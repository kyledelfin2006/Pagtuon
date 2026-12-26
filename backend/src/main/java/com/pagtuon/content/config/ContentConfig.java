package com.pagtuon.content.config;

import com.pagtuon.content.service.ContentCatalog;
import com.pagtuon.content.service.ContentLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class ContentConfig {

    /** Invalid content makes this bean fail, which stops the application from starting. */
    @Bean
    ContentCatalog contentCatalog(ContentProperties properties) {
        return new ContentLoader().load(folder(properties.path()));
    }

    /** Without a configured path, works from the repository root and from backend/. */
    private static Path folder(String configured) {
        if (configured != null && !configured.isBlank()) {
            return Path.of(configured);
        }
        Path here = Path.of("content");
        return Files.isDirectory(here) ? here : Path.of("..", "content");
    }
}
