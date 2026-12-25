package com.pagtuon.progress;

import com.fasterxml.jackson.annotation.JsonProperty;

public enum ScenarioStatus {
    @JsonProperty("locked") LOCKED,
    @JsonProperty("open") OPEN,
    @JsonProperty("done") DONE
}
