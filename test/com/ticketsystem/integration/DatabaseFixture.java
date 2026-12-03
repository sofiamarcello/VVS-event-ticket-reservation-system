package com.ticketsystem.integration;

import com.ticketsystem.model.Event;
import com.ticketsystem.model.EventType;
import com.ticketsystem.model.TicketCategory;
import com.ticketsystem.model.User;
import com.ticketsystem.repository.EventRepository;
import com.ticketsystem.repository.ReservationRepository;
import com.ticketsystem.repository.TicketCategoryRepository;
import com.ticketsystem.repository.UserRepository;
import com.ticketsystem.service.EventService;
import com.ticketsystem.service.ReservationService;
import com.ticketsystem.service.UserService;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Soporte para las pruebas de integracion: crea una base de datos H2 en memoria
 * (modo PostgreSQL), con las mismas tablas que usan los repositorios, y monta
 * repositorios y servicios reales sobre ella. No es una prueba en si misma.
 *
 * El esquema se ha deducido de las consultas SQL de los repositorios, porque el
 * proyecto no incluye un script SQL. No se han definido claves foraneas.
 */
public final class DatabaseFixture implements AutoCloseable {

    private final String url;
    private final Connection connection;

    public final UserRepository userRepository;
    public final EventRepository eventRepository;
    public final TicketCategoryRepository ticketCategoryRepository;
    public final ReservationRepository reservationRepository;
    public final EventService eventService;
    public final ReservationService reservationService;
    public final UserService userService;

    public DatabaseFixture() throws SQLException {
        url = "jdbc:h2:mem:t" + UUID.randomUUID().toString().replace("-", "")
                + ";MODE=PostgreSQL;DB_CLOSE_DELAY=-1";
        connection = DriverManager.getConnection(url);
        createSchema();

        userRepository = new UserRepository(connection);
        eventRepository = new EventRepository(connection, userRepository);
        ticketCategoryRepository = new TicketCategoryRepository(connection);
        reservationRepository = new ReservationRepository(connection, userRepository);
        eventService = new EventService(eventRepository, ticketCategoryRepository);
        userService = new UserService(userRepository);
        reservationService = new ReservationService(
                eventService, reservationRepository, ticketCategoryRepository);
    }

    private void createSchema() throws SQLException {
        String[] ddl = {
            "CREATE TABLE users ("
                + "user_id UUID PRIMARY KEY, username VARCHAR(100) NOT NULL, "
                + "password VARCHAR(255) NOT NULL, role VARCHAR(50))",
            "CREATE TABLE events ("
                + "event_id UUID PRIMARY KEY, name VARCHAR(200) NOT NULL, "
                + "event_date TIMESTAMP NOT NULL, location VARCHAR(200), "
                + "organizer_id UUID, event_type VARCHAR(50))",
            "CREATE TABLE ticket_categories ("
                + "category_id UUID PRIMARY KEY, event_id UUID, name VARCHAR(100), "
                + "price DOUBLE PRECISION, available_tickets INT)",
            "CREATE TABLE reservations ("
                + "reservation_id UUID PRIMARY KEY, event_id UUID, category_id UUID, "
                + "quantity INT, reservation_date TIMESTAMP, status VARCHAR(20), user_id UUID)"
        };
        try (Statement st = connection.createStatement()) {
            for (String sql : ddl) {
                st.execute(sql);
            }
        }
    }

    public User createUser(String username) {
        User user = new User(username, "secret", "USER");
        userRepository.save(user);
        return user;
    }

    public Event createEvent(User organizer, LocalDateTime date) {
        return createEvent(organizer, date, EventType.CONCERT);
    }

    public Event createEvent(User organizer, LocalDateTime date, EventType type) {
        Event event = new Event("Concierto", date, "Madrid", type, organizer);
        eventRepository.save(event);
        return event;
    }

    public TicketCategory createCategory(Event event, int availableTickets) {
        TicketCategory category = new TicketCategory("General", event, 25.0, availableTickets);
        ticketCategoryRepository.save(category);
        return category;
    }

    /** Confirma lo preparado en el escenario, para separarlo de lo que se prueba. */
    public void commit() throws SQLException {
        if (!connection.getAutoCommit()) {
            connection.commit();
        }
    }

    /**
     * Lee las entradas disponibles desde una conexion distinta, por lo que solo ve
     * los cambios confirmados (commit) en la base de datos.
     */
    public int availableTicketsSeenByAnotherConnection(UUID categoryId) throws SQLException {
        String sql = "SELECT available_tickets FROM ticket_categories WHERE category_id = ?";
        try (Connection other = DriverManager.getConnection(url);
             PreparedStatement st = other.prepareStatement(sql)) {
            st.setObject(1, categoryId);
            try (ResultSet rs = st.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    /**
     * Ejecuta un SELECT COUNT(*) desde una conexion distinta, por lo que solo cuenta
     * los cambios ya confirmados (commit) en la base de datos.
     */
    public int countSeenByAnotherConnection(String sql, Object... params) throws SQLException {
        try (Connection other = DriverManager.getConnection(url);
             PreparedStatement st = other.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) {
                st.setObject(i + 1, params[i]);
            }
            try (ResultSet rs = st.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    @Override
    public void close() throws SQLException {
        try (Statement st = connection.createStatement()) {
            st.execute("DROP ALL OBJECTS");
        }
        connection.close();
    }
}
