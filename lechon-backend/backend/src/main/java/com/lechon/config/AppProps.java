package com.lechon.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

@ConfigurationProperties(prefix = "app")
public record AppProps(
        String supabaseUrl,
        String serviceRoleKey,
        @DefaultValue("") String jwtSecret,
        String idEncryptionKey,
        @DefaultValue("id-uploads") String idBucket,
        @DefaultValue("Asia/Manila") String timezone,
        @DefaultValue("http://localhost:3000") String corsOrigins) {
}
