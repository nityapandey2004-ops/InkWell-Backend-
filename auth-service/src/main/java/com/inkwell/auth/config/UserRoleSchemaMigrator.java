package com.inkwell.auth.config;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
@RequiredArgsConstructor
public class UserRoleSchemaMigrator implements ApplicationRunner {

    private static final Logger logger = LoggerFactory.getLogger(UserRoleSchemaMigrator.class);

    private final JdbcTemplate jdbcTemplate;

    @Override
    public void run(ApplicationArguments args) throws Exception {
        String databaseProductName;
        try (Connection connection = jdbcTemplate.getDataSource().getConnection()) {
            databaseProductName = connection.getMetaData().getDatabaseProductName();
        }

        if (!databaseProductName.toLowerCase(Locale.ROOT).contains("mysql")) {
            logger.info("Skipping users.role enum migration for non-MySQL database '{}'.", databaseProductName);
            return;
        }

        String databaseName = jdbcTemplate.queryForObject("SELECT DATABASE()", String.class);
        if (databaseName == null || !roleColumnExists(databaseName)) {
            logger.info("Skipping users.role enum migration because users.role does not exist yet.");
            return;
        }

        String columnType = jdbcTemplate.queryForObject("""
                SELECT COLUMN_TYPE
                FROM INFORMATION_SCHEMA.COLUMNS
                WHERE TABLE_SCHEMA = ?
                  AND TABLE_NAME = 'users'
                  AND COLUMN_NAME = 'role'
                """, String.class, databaseName);

        if (columnType != null && columnType.toUpperCase().contains("'PRO'")) {
            return;
        }

        jdbcTemplate.execute("ALTER TABLE users MODIFY COLUMN role ENUM('READER','PRO','AUTHOR','ADMIN') NOT NULL");
        logger.info("Updated users.role enum to include PRO.");
    }

    private boolean roleColumnExists(String databaseName) throws Exception {
        Connection connection = jdbcTemplate.getDataSource().getConnection();
        DatabaseMetaData metaData = connection.getMetaData();
        try (ResultSet columns = metaData.getColumns(databaseName, null, "users", "role")) {
            return columns.next();
        } finally {
            connection.close();
        }
    }
}
