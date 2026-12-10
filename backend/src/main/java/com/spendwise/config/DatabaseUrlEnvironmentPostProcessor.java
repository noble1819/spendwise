package com.spendwise.config;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.env.EnvironmentPostProcessor;
import org.springframework.core.Ordered;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.MapPropertySource;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/**
 * Maps Render/Neon DATABASE_URL (postgres://…) into Spring datasource properties.
 * Always wins over Docker Compose defaults like jdbc:postgresql://postgres:5432/...
 */
public class DatabaseUrlEnvironmentPostProcessor implements EnvironmentPostProcessor, Ordered {

    @Override
    public void postProcessEnvironment(ConfigurableEnvironment environment, SpringApplication application) {
        String databaseUrl = firstNonBlank(
                environment.getProperty("DATABASE_URL"),
                environment.getProperty("database_url")
        );
        if (databaseUrl == null) {
            String existing = environment.getProperty("DB_URL");
            if (existing == null || existing.contains("://postgres:") || existing.contains("@postgres:")) {
                // Leave unset so misconfiguration is obvious in logs rather than UnknownHostException: postgres
                System.err.println("WARN: DATABASE_URL is not set. Set it to your Neon connection string on Render.");
            }
            return;
        }

        try {
            Map<String, Object> props = parseDatabaseUrl(databaseUrl);
            environment.getPropertySources().addFirst(new MapPropertySource("neonDatabaseUrl", props));
            System.out.println("INFO: Configured datasource from DATABASE_URL host=" + props.get("spendwise.db.host"));
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to parse DATABASE_URL", ex);
        }
    }

    static Map<String, Object> parseDatabaseUrl(String databaseUrl) {
        String normalized = databaseUrl.trim()
                .replace("postgres://", "postgresql://");
        if (!normalized.startsWith("postgresql://")) {
            throw new IllegalArgumentException("DATABASE_URL must start with postgres:// or postgresql://");
        }

        String withoutScheme = normalized.substring("postgresql://".length());
        int at = withoutScheme.lastIndexOf('@');
        if (at < 0) {
            throw new IllegalArgumentException("DATABASE_URL missing @host section");
        }
        String userInfo = withoutScheme.substring(0, at);
        String hostPath = withoutScheme.substring(at + 1);
        int colon = userInfo.indexOf(':');
        if (colon < 0) {
            throw new IllegalArgumentException("DATABASE_URL missing user:password");
        }
        String user = decode(userInfo.substring(0, colon));
        String password = decode(userInfo.substring(colon + 1));

        String hostPortAndDb = hostPath;
        String query = "";
        int q = hostPath.indexOf('?');
        if (q >= 0) {
            query = hostPath.substring(q + 1);
            hostPortAndDb = hostPath.substring(0, q);
        }
        int slash = hostPortAndDb.indexOf('/');
        if (slash < 0) {
            throw new IllegalArgumentException("DATABASE_URL missing database name");
        }
        String hostPort = hostPortAndDb.substring(0, slash);
        String dbName = hostPortAndDb.substring(slash + 1);
        String host;
        int port = 5432;
        if (hostPort.startsWith("[")) {
            // IPv6 — uncommon for Neon
            host = hostPort;
        } else if (hostPort.contains(":")) {
            host = hostPort.substring(0, hostPort.lastIndexOf(':'));
            port = Integer.parseInt(hostPort.substring(hostPort.lastIndexOf(':') + 1));
        } else {
            host = hostPort;
        }

        if (query.isBlank()) {
            query = "sslmode=require";
        } else if (!query.toLowerCase().contains("sslmode=")) {
            query = query + "&sslmode=require";
        }

        String jdbc = "jdbc:postgresql://" + host + ":" + port + "/" + dbName + "?" + query;

        Map<String, Object> props = new HashMap<>();
        props.put("spring.datasource.url", jdbc);
        props.put("spring.datasource.username", user);
        props.put("spring.datasource.password", password);
        props.put("spring.datasource.driver-class-name", "org.postgresql.Driver");
        props.put("DB_URL", jdbc);
        props.put("DB_USER", user);
        props.put("DB_PASSWORD", password);
        props.put("DB_DRIVER", "org.postgresql.Driver");
        props.put("spendwise.db.host", host);
        return props;
    }

    private static String decode(String value) {
        return URLDecoder.decode(value, StandardCharsets.UTF_8);
    }

    private static String firstNonBlank(String... values) {
        for (String value : values) {
            if (value != null && !value.isBlank()) {
                return value;
            }
        }
        return null;
    }

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE;
    }
}
