package com.spendwise.config;

import com.zaxxer.hikari.HikariDataSource;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.util.StringUtils;

import javax.sql.DataSource;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;

/**
 * Prod datasource from Neon/Render DATABASE_URL (postgres://…),
 * avoiding unresolved ${DB_URL} placeholders when env post-processors are skipped.
 */
@Configuration
@Profile("prod")
public class ProdDataSourceConfig {

    @Bean
    public DataSource dataSource() {
        String databaseUrl = firstEnv("DATABASE_URL", "database_url");
        if (!StringUtils.hasText(databaseUrl)) {
            String jdbc = firstEnv("DB_URL", "SPRING_DATASOURCE_URL");
            String user = firstEnv("DB_USER", "SPRING_DATASOURCE_USERNAME");
            String password = firstEnv("DB_PASSWORD", "SPRING_DATASOURCE_PASSWORD");
            if (!StringUtils.hasText(jdbc) || jdbc.contains("${")) {
                throw new IllegalStateException(
                        "Set DATABASE_URL to your Neon connection string (postgresql://…) in Render Environment"
                );
            }
            return hikari(jdbc, user, password);
        }

        Parsed parsed = parse(databaseUrl);
        System.out.println("INFO: Prod DataSource using host=" + parsed.host);
        return hikari(parsed.jdbcUrl, parsed.user, parsed.password);
    }

    private static DataSource hikari(String jdbcUrl, String user, String password) {
        HikariDataSource ds = new HikariDataSource();
        ds.setJdbcUrl(jdbcUrl);
        ds.setUsername(user);
        ds.setPassword(password == null ? "" : password);
        ds.setDriverClassName("org.postgresql.Driver");
        ds.setMaximumPoolSize(5);
        return ds;
    }

    static Parsed parse(String databaseUrl) {
        String normalized = databaseUrl.trim().replace("postgres://", "postgresql://");
        if (!normalized.startsWith("postgresql://")) {
            throw new IllegalArgumentException("DATABASE_URL must start with postgres:// or postgresql://");
        }
        String withoutScheme = normalized.substring("postgresql://".length());
        int at = withoutScheme.lastIndexOf('@');
        if (at < 0) {
            throw new IllegalArgumentException("DATABASE_URL missing @host");
        }
        String userInfo = withoutScheme.substring(0, at);
        String hostPath = withoutScheme.substring(at + 1);
        int colon = userInfo.indexOf(':');
        if (colon < 0) {
            throw new IllegalArgumentException("DATABASE_URL missing user:password");
        }
        String user = decode(userInfo.substring(0, colon));
        String password = decode(userInfo.substring(colon + 1));

        String query = "";
        int q = hostPath.indexOf('?');
        String hostPortAndDb = hostPath;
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
        if (hostPort.contains(":")) {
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
        return new Parsed(jdbc, user, password, host);
    }

    private static String decode(String value) {
        return URLDecoder.decode(value, StandardCharsets.UTF_8);
    }

    private static String firstEnv(String... keys) {
        for (String key : keys) {
            String value = System.getenv(key);
            if (StringUtils.hasText(value)) {
                return value;
            }
        }
        return null;
    }

    record Parsed(String jdbcUrl, String user, String password, String host) {
    }
}
