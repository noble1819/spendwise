package com.spendwise.config;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.env.EnvironmentPostProcessor;
import org.springframework.core.Ordered;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.MapPropertySource;

import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/**
 * Maps Render/Neon DATABASE_URL (postgres://…) into Spring datasource properties.
 */
public class DatabaseUrlEnvironmentPostProcessor implements EnvironmentPostProcessor, Ordered {

    @Override
    public void postProcessEnvironment(ConfigurableEnvironment environment, SpringApplication application) {
        String databaseUrl = environment.getProperty("DATABASE_URL");
        if (databaseUrl == null || databaseUrl.isBlank()) {
            return;
        }
        if (environment.getProperty("DB_URL") != null && !environment.getProperty("DB_URL").isBlank()) {
            return;
        }

        try {
            String normalized = databaseUrl.replace("postgres://", "postgresql://");
            URI uri = URI.create(normalized);
            String userInfo = uri.getUserInfo();
            if (userInfo == null || !userInfo.contains(":")) {
                throw new IllegalArgumentException("DATABASE_URL missing user:password");
            }
            String user = URLDecoder.decode(userInfo.substring(0, userInfo.indexOf(':')), StandardCharsets.UTF_8);
            String password = URLDecoder.decode(userInfo.substring(userInfo.indexOf(':') + 1), StandardCharsets.UTF_8);
            String host = uri.getHost();
            int port = uri.getPort() > 0 ? uri.getPort() : 5432;
            String path = uri.getPath() == null ? "" : uri.getPath();
            String dbName = path.startsWith("/") ? path.substring(1) : path;
            String query = uri.getRawQuery();
            String jdbc = "jdbc:postgresql://" + host + ":" + port + "/" + dbName
                    + (query == null || query.isBlank() ? "" : "?" + query);

            Map<String, Object> props = new HashMap<>();
            props.put("spring.datasource.url", jdbc);
            props.put("spring.datasource.username", user);
            props.put("spring.datasource.password", password);
            props.put("spring.datasource.driver-class-name", "org.postgresql.Driver");
            props.put("DB_URL", jdbc);
            props.put("DB_USER", user);
            props.put("DB_PASSWORD", password);
            props.put("DB_DRIVER", "org.postgresql.Driver");

            environment.getPropertySources().addFirst(new MapPropertySource("databaseUrl", props));
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to parse DATABASE_URL", ex);
        }
    }

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE + 10;
    }
}
