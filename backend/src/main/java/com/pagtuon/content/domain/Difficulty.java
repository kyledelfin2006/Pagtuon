package com.pagtuon.content.domain;

import com.fasterxml.jackson.annotation.JsonProperty;

/** How hard a scenario is, as judged by its author. It only informs learners: XP is the same for all. */
public enum Difficulty {
    @JsonProperty("beginner") BEGINNER,
    @JsonProperty("intermediate") INTERMEDIATE,
    @JsonProperty("advanced") ADVANCED
}
