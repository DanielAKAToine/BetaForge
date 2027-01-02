package com.betaforge.application;

import com.fasterxml.jackson.annotation.JsonProperty;

public enum ApplicationStatus {
    @JsonProperty("pending") PENDING,
    @JsonProperty("approved") APPROVED,
    @JsonProperty("rejected") REJECTED
}
