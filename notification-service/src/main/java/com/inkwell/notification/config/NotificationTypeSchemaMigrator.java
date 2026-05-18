package com.inkwell.notification.config;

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
public class NotificationTypeSchemaMigrator implements ApplicationRunner {

    private static final Logger logger = LoggerFactory.getLogger(NotificationTypeSchemaMigrator.class);

    private final JdbcTemplate jdbcTemplate;

    @Override
    public void run(ApplicationArguments args) throws Exception {
        String databaseProductName;
        try (Connection connection = jdbcTemplate.getDataSource().getConnection()) {
            databaseProductName = connection.getMetaData().getDatabaseProductName();
        }

        if (!databaseProductName.toLowerCase(Locale.ROOT).contains("mysql")) {
            return;
        }

        String databaseName = jdbcTemplate.queryForObject("SELECT DATABASE()", String.class);
        if (databaseName == null || !typeColumnExists(databaseName)) {
            return;
        }

        String columnType = jdbcTemplate.queryForObject("""
                SELECT COLUMN_TYPE
                FROM INFORMATION_SCHEMA.COLUMNS
                WHERE TABLE_SCHEMA = ?
                  AND TABLE_NAME = 'notifications'
                  AND COLUMN_NAME = 'type'
                """, String.class, databaseName);

        if (columnType != null && columnType.toUpperCase(Locale.ROOT).contains("'FOLLOW'")) {
            return;
        }

        jdbcTemplate.execute("ALTER TABLE notifications MODIFY COLUMN type ENUM('NEW_COMMENT','COMMENT_REPLY','MENTION','NEW_POST','FOLLOW','LIKE','BROADCAST') NOT NULL");
        logger.info("Updated notifications.type enum to include FOLLOW.");
    }

    private boolean typeColumnExists(String databaseName) throws Exception {
        Connection connection = jdbcTemplate.getDataSource().getConnection();
        DatabaseMetaData metaData = connection.getMetaData();
        try (ResultSet columns = metaData.getColumns(databaseName, null, "notifications", "type")) {
            return columns.next();
        } finally {
            connection.close();
        }
    }
}
