package com.betaforge.user;

import com.fasterxml.jackson.annotation.JsonProperty;

public enum ProfileType {
    @JsonProperty("player") PLAYER,
    @JsonProperty("developer") DEVELOPER
}
