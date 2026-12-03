package com.ticketsystem.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.sql.Connection;
import java.time.LocalDateTime;
import java.util.Optional;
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

class RepositoryCoverageTest {
    @Test
    void userRepositorySupportsCrudAndUsernameLookup() throws Exception {
        try (Connection connection = DatabaseTestSupport.openConnection()) {
            UserRepository repository = new UserRepository(connection);
            UUID userId = UUID.randomUUID();
            User user = new User(userId, "sample", "password", "USER");
            repository.save(user);

            assertEquals("sample", repository.findById(userId).orElseThrow().getUsername());
            assertEquals("password", repository.findByUsername("sample").orElseThrow().getPassword());
            assertEquals(1, repository.findAll().size());

            User updated = new User(userId, "updated", "new-password", "USER");
            repository.update(userId, updated);
            assertEquals("updated", repository.findById(userId).orElseThrow().getUsername());
            assertTrue(repository.findByUsername("missing").isEmpty());

            repository.deleteById(userId);
            assertTrue(repository.findById(userId).isEmpty());
            assertTrue(repository.findAll().isEmpty());
        }
    }

    @Test
    void eventRepositorySupportsCrudAndEventQueries() throws Exception {
        try (Connection connection = DatabaseTestSupport.openConnection()) {
            UserRepository userRepository = new UserRepository(connection);
            User organizer = new User("organizer", "password", "FIRM");
            userRepository.save(organizer);
            EventRepository repository = new EventRepository(connection, userRepository);
            LocalDateTime eventDate = LocalDateTime.now().plusDays(2).withSecond(0).withNano(0);
            Event event = new Event("Sample Event", eventDate, "Coruña", EventType.CONCERT, organizer);
            repository.save(event);

            assertEquals(event.getName(), repository.findById(event.getEventId()).orElseThrow().getName());
            assertTrue(repository.findById(UUID.randomUUID()).isEmpty());
            assertEquals(1, repository.findAll().size());
            assertEquals(1, repository.findEventsByTimeInterval(
                    eventDate.minusDays(1), eventDate.plusDays(1)).size());
            assertTrue(repository.findEventsByTimeInterval(
                    eventDate.plusDays(1), eventDate.plusDays(2)).isEmpty());
            assertEquals(1, repository.findEventsByOrganizer(organizer.getUserId()).size());
            assertTrue(repository.findEventsByOrganizer(UUID.randomUUID()).isEmpty());

            User missingOrganizer = new User("missing", "password", "FIRM");
            Event orphanedEvent = new Event("Orphaned Event", eventDate, "Coruña",
                    EventType.CONCERT, missingOrganizer);
            repository.save(orphanedEvent);
            assertTrue(repository.findById(orphanedEvent.getEventId()).isEmpty());
            assertEquals(1, repository.findAll().size());
            assertEquals(1, repository.findEventsByTimeInterval(
                    eventDate.minusDays(1), eventDate.plusDays(1)).size());
            assertTrue(repository.findEventsByOrganizer(missingOrganizer.getUserId()).isEmpty());

            Event updated = new Event(event.getEventId(), "Updated Event", eventDate.plusHours(1),
                    "Lisbon", EventType.THEATRE, organizer);
            repository.update(event.getEventId(), updated);
            assertEquals("Updated Event", repository.findById(event.getEventId()).orElseThrow().getName());

            repository.deleteById(event.getEventId());
            assertTrue(repository.findAll().isEmpty());
        }
    }

    @Test
    void ticketCategoryRepositorySupportsCrudAndEventLookup() throws Exception {
        try (Connection connection = DatabaseTestSupport.openConnection()) {
            TicketCategoryRepository repository = new TicketCategoryRepository(connection);
            Event event = event();
            TicketCategory category = new TicketCategory("Standard", event, 20.0, 10);
            repository.save(category);

            TicketCategory loaded = repository.findById(category.getCategoryId()).orElseThrow();
            assertEquals("Standard", loaded.getName());
            assertEquals(20.0, loaded.getPrice());
            assertEquals(10, loaded.getAvailableTickets());
            assertTrue(repository.findById(UUID.randomUUID()).isEmpty());
            assertEquals(1, repository.findAll().size());
            assertEquals(1, repository.findAllByEvent(event.getEventId()).size());
            assertTrue(repository.findAllByEvent(UUID.randomUUID()).isEmpty());

            TicketCategory updated = new TicketCategory(category.getCategoryId(), "VIP", 50.0, 5);
            repository.update(category.getCategoryId(), updated);
            assertEquals("VIP", repository.findById(category.getCategoryId()).orElseThrow().getName());

            repository.deleteById(category.getCategoryId());
            assertTrue(repository.findAll().isEmpty());
        }
    }

    @Test
    void reservationRepositorySupportsCrudAndUserLookup() throws Exception {
        try (Connection connection = DatabaseTestSupport.openConnection()) {
            UserRepository userRepository = new UserRepository(connection);
            User organizer = new User("organizer", "password", "FIRM");
            User customer = new User("customer", "password", "USER");
            userRepository.save(organizer);
            userRepository.save(customer);

            Event event = event();
            EventRepository eventRepository = new EventRepository(connection, userRepository);
            eventRepository.save(event);
            TicketCategory category = new TicketCategory("Standard", event, 20.0, 10);
            TicketCategoryRepository categoryRepository = new TicketCategoryRepository(connection);
            categoryRepository.save(category);

            ReservationRepository repository = new ReservationRepository(connection, userRepository);
            Reservation reservation = new Reservation(event, category, 2, customer.getUserId());
            repository.save(reservation);
            assertEquals(2, repository.findById(reservation.getReservationId())
                    .orElseThrow().getQuantity());
            assertTrue(repository.findById(UUID.randomUUID()).isEmpty());
            assertEquals(1, repository.findAllByUser(customer.getUserId()).size());
            assertTrue(repository.findAllByUser(UUID.randomUUID()).isEmpty());
            assertTrue(repository.findAll().isEmpty());

            Reservation cancelled = new Reservation(reservation.getReservationId(), event, category,
                    2, reservation.getReservationDate(), "CANCELLED", customer.getUserId());
            repository.update(reservation.getReservationId(), cancelled);
            assertEquals("CANCELLED", repository.findById(reservation.getReservationId())
                    .orElseThrow().getStatus());

            Reservation withoutUser = new Reservation(reservation.getReservationId(), event, category,
                    2, reservation.getReservationDate(), "CANCELLED", null);
            repository.update(reservation.getReservationId(), withoutUser);
            assertNull(repository.findById(reservation.getReservationId()).orElseThrow().getUserId());
            assertThrows(RuntimeException.class,
                    () -> repository.update(UUID.randomUUID(), reservation));

            repository.deleteById(reservation.getReservationId());
            assertFalse(repository.findById(reservation.getReservationId()).isPresent());
        }
    }

    private Event event() {
        return new Event("Sample Event", LocalDateTime.now().plusDays(1), "Coruña",
                EventType.CONCERT, new User("organizer", "password", "FIRM"));
    }
}
