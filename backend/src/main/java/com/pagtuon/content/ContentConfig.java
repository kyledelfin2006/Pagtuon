package com.pagtuon.content;

import java.nio.file.Files;
import java.nio.file.Path;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
class ContentConfig {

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
