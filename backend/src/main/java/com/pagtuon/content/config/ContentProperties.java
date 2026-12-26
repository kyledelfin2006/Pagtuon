package com.pagtuon.content.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("pagtuon.content")
public record ContentProperties(String path) {
}
