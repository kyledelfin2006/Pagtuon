package com.pagtuon.content.domain;

import com.fasterxml.jackson.annotation.JsonProperty;

/** Where a character says something: in the team's group chat or in a personal message. */
public enum Channel {
    @JsonProperty("group") GROUP,
    @JsonProperty("direct") DIRECT
}
