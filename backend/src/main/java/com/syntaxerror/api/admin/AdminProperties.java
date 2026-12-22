package com.syntaxerror.api.admin;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "admin")
public record AdminProperties(String username, String password, String jwtSecret, long tokenMinutes) {
}
