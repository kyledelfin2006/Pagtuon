package com.pagtuon.content;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("pagtuon.content")
public record ContentProperties(String path) {
}
