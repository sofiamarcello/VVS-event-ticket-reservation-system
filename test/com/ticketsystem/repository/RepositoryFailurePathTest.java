package com.ticketsystem.repository;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.time.LocalDateTime;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import com.ticketsystem.model.Event;
import com.ticketsystem.model.EventType;
import com.ticketsystem.model.Reservation;
import com.ticketsystem.model.TicketCategory;
import com.ticketsystem.model.User;
import com.ticketsystem.repository.EventRepository;
import com.ticketsystem.repository.ReservationRepository;
import com.ticketsystem.repository.TicketCategoryRepository;
import com.ticketsystem.repository.UserRepository;
import com.ticketsystem.support.DatabaseTestSupport;

class RepositoryFailurePathTest {
    @Test
    void repositoriesHandleSqlFailuresAccordingToTheirContracts() throws Exception {
        Connection connection = DatabaseTestSupport.openConnection();
        UserRepository users = new UserRepository(connection);
        EventRepository events = new EventRepository(connection, users);
        TicketCategoryRepository categories = new TicketCategoryRepository(connection);
        ReservationRepository reservations = new ReservationRepository(connection, users);
        User user = new User("user", "password", "USER");
        Event event = new Event("Event", LocalDateTime.now().plusDays(1), "Coruña",
                EventType.CONCERT, user);
        TicketCategory category = new TicketCategory("Standard", event, 20.0, 3);
        Reservation reservation = new Reservation(event, category, 1, user.getUserId());
        connection.close();

        assertThrows(RuntimeException.class, () -> users.save(user));
        assertThrows(RuntimeException.class, () -> users.findById(user.getUserId()));
        assertThrows(RuntimeException.class, users::findAll);
        assertThrows(RuntimeException.class, () -> users.findByUsername(user.getUsername()));
        suppressStderr(() -> {
            users.deleteById(user.getUserId());
            users.update(user.getUserId(), user);
        });

        suppressStderr(() -> {
            categories.save(category);
            categories.findById(category.getCategoryId());
            categories.findAll();
            categories.deleteById(category.getCategoryId());
            categories.update(category.getCategoryId(), category);
        });
        assertThrows(RuntimeException.class, () -> categories.findAllByEvent(event.getEventId()));

        suppressStderr(() -> {
            events.save(event);
            events.findById(event.getEventId());
            events.findAll();
            events.deleteById(event.getEventId());
            events.update(event.getEventId(), event);
        });
        assertThrows(RuntimeException.class,
                () -> events.findEventsByTimeInterval(LocalDateTime.now(), LocalDateTime.now().plusDays(1)));
        assertThrows(RuntimeException.class, () -> events.findEventsByOrganizer(user.getUserId()));

        suppressStderr(() -> {
            reservations.save(reservation);
            assertTrue(reservations.findById(reservation.getReservationId()).isEmpty());
            reservations.deleteById(reservation.getReservationId());
        });
        assertThrows(RuntimeException.class,
                () -> reservations.update(reservation.getReservationId(), reservation));
        assertThrows(RuntimeException.class, () -> reservations.findAllByUser(user.getUserId()));
    }

    private void suppressStderr(Runnable operation) {
        PrintStream originalError = System.err;
        try (PrintStream capturedError = new PrintStream(new ByteArrayOutputStream(), true,
                StandardCharsets.UTF_8)) {
            System.setErr(capturedError);
            operation.run();
        } finally {
            System.setErr(originalError);
        }
    }
}
