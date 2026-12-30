package com.travel.common;

/** The signed-in user, as carried by the JWT. This is the security principal in every service. */
public record AuthUser(Long id, String email, String name, String role) {

    public boolean isAdmin() {
        return "ADMIN".equals(role);
    }
}
