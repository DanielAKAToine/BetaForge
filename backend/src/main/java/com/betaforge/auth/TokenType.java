package com.betaforge.auth;

import java.time.Duration;

public enum TokenType {
    VERIFY(Duration.ofHours(24)),
    RESET(Duration.ofHours(1));

    final Duration validity;

    TokenType(Duration validity) {
        this.validity = validity;
    }
}
