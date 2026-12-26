package com.pagtuon.content.domain;

import com.fasterxml.jackson.annotation.JsonProperty;

public record Evidence(Type type, String content) {

    public enum Type {
        @JsonProperty("log") LOG,
        @JsonProperty("ticket") TICKET,
        @JsonProperty("code") CODE
    }
}
