package com.betaforge.config;

import com.betaforge.user.ProfileType;
import com.betaforge.user.User;
import org.springframework.http.HttpStatus;

/** Small permission and validation checks shared by the controllers. */
public final class Guard {
    private Guard() {
    }

    public static void require(boolean allowed) {
        if (!allowed) {
            throw new ApiException(HttpStatus.FORBIDDEN, "You are not allowed to do this.");
        }
    }

    public static void require(User user, ProfileType type) {
        require(user.getProfileType() == type);
    }

    public static ApiException notFound() {
        return new ApiException(HttpStatus.NOT_FOUND, "Not found.");
    }

    public static ApiException conflict(String message) {
        return new ApiException(HttpStatus.CONFLICT, message);
    }
}
