package com.docspace.config;

/** What we keep in the SecurityContext after the token is verified. */
public record AuthenticatedUser(Long id, String email) {
}
