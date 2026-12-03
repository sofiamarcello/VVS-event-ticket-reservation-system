package com.ticketsystem.support;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.UUID;

public final class DatabaseTestSupport {
    private DatabaseTestSupport() {
    }

    public static Connection openConnection() throws SQLException {
        String databaseName = "ticket_test_" + UUID.randomUUID().toString().replace("-", "");
        Connection connection = DriverManager.getConnection(
                "jdbc:h2:mem:" + databaseName + ";MODE=PostgreSQL;DB_CLOSE_DELAY=-1", "sa", "");
        try (Statement statement = connection.createStatement()) {
            statement.execute("CREATE TABLE users (user_id UUID PRIMARY KEY, username VARCHAR(255), "
                    + "password VARCHAR(255), role VARCHAR(50))");
            statement.execute("CREATE TABLE events (event_id UUID PRIMARY KEY, name VARCHAR(255), "
                    + "event_date TIMESTAMP, location VARCHAR(255), organizer_id UUID, event_type VARCHAR(50))");
            statement.execute("CREATE TABLE ticket_categories (category_id UUID PRIMARY KEY, event_id UUID, "
                    + "name VARCHAR(255), price DOUBLE, available_tickets INT)");
            statement.execute("CREATE TABLE reservations (reservation_id UUID PRIMARY KEY, event_id UUID, "
                    + "category_id UUID, quantity INT, reservation_date TIMESTAMP, status VARCHAR(50), user_id UUID)");
        }
        return connection;
    }
}
