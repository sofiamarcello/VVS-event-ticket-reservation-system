package com.ticketsystem.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import com.ticketsystem.model.Event;
import com.ticketsystem.model.EventType;
import com.ticketsystem.model.Reservation;
import com.ticketsystem.model.TicketCategory;
import com.ticketsystem.model.User;
import com.ticketsystem.repository.ReservationRepository;
import com.ticketsystem.repository.TicketCategoryRepository;
import com.ticketsystem.service.EventService;
import com.ticketsystem.service.ReservationService;

import net.jqwik.api.ForAll;
import net.jqwik.api.Property;
import net.jqwik.api.constraints.IntRange;

class ReservationServiceTest {
    /// Probas de integración: dinámicas funcionais de caixa negra
    /// (servizo + modelo; repositorios simulados), para os tres casos de reserva/cancelación.
    @Property(tries = 250)
    void createReservationReducesAvailability(
            @ForAll @IntRange(min = 1, max = 1000) int available,
            @ForAll @IntRange(min = 1, max = 1000) int quantitySeed) {
        int quantity = 1 + (quantitySeed - 1) % available;
        Fixture fixture = fixture(available);
        fixture.service.createReservation(fixture.event.getEventId(), fixture.category.getCategoryId(),
                quantity, null);

        assertEquals(available - quantity, fixture.category.getAvailableTickets());
    }

    @Property(tries = 250)
    void createReservationRejectsQuantityAboveAvailability(
            @ForAll @IntRange(min = 0, max = 1000) int available,
            @ForAll @IntRange(min = 1, max = 1000) int excess) {
        Fixture fixture = fixture(available);

        assertThrows(IllegalArgumentException.class,
                () -> fixture.service.createReservation(fixture.event.getEventId(),
                        fixture.category.getCategoryId(), available + excess, null));
    }

    @Property(tries = 250)
    void cancellingThroughServiceRestoresAvailability(
            @ForAll @IntRange(min = 1, max = 1000) int available,
            @ForAll @IntRange(min = 1, max = 1000) int quantitySeed) {
        int quantity = 1 + (quantitySeed - 1) % available;
        Fixture fixture = fixture(available);
        Reservation reservation = fixture.service.createReservation(fixture.event.getEventId(),
                fixture.category.getCategoryId(), quantity, null);
        fixture.service.cancelReservation(reservation.getReservationId());

        assertEquals(available, fixture.category.getAvailableTickets());
    }

    @Test
    void serviceHandlesMissingEntitiesAndExposesRepositoryQueries() {
        Fixture fixture = fixture(3);

        assertThrows(IllegalArgumentException.class,
                () -> fixture.service.createReservation(UUID.randomUUID(),
                        fixture.category.getCategoryId(), 1, null));
        assertThrows(IllegalArgumentException.class,
                () -> fixture.service.createReservation(fixture.event.getEventId(),
                        UUID.randomUUID(), 1, null));
        assertNull(fixture.service.getReservationById(UUID.randomUUID()));
        fixture.service.cancelReservation(UUID.randomUUID());

        Reservation reservation = fixture.service.createReservation(fixture.event.getEventId(),
                fixture.category.getCategoryId(), 1, null);
        assertEquals(reservation, fixture.service.getReservationById(reservation.getReservationId()));
        assertEquals(List.of(reservation), fixture.service.getReservationsByUserId(null));
        assertEquals(List.of(reservation), fixture.service.getAllReservations());
    }

    private Fixture fixture(int available) {
        Event event = new Event("Sample Event", LocalDateTime.now().plusDays(1), "Coruña",
                EventType.CONCERT, new User("organizer", "password", "organizer"));
        TicketCategory category = new TicketCategory("Standard", event, 20.0, available);

        EventService eventService = new StubEventService(event);
        ReservationRepository reservationRepository = new StubReservationRepository();
        TicketCategoryRepository ticketCategoryRepository = new StubTicketCategoryRepository(category);

        ReservationService service = new ReservationService(
                eventService, reservationRepository, ticketCategoryRepository);
        return new Fixture(service, event, category);
    }

    private static class StubEventService extends EventService {
        private final Event event;

        private StubEventService(Event event) {
            super(null, null);
            this.event = event;
        }

        @Override
        public Event getEventById(UUID eventId) {
            return event != null && event.getEventId().equals(eventId) ? event : null;
        }
    }

    private static class StubReservationRepository extends ReservationRepository {
        private final Map<UUID, Reservation> reservations = new HashMap<>();

        private StubReservationRepository() {
            super(null, null);
        }

        @Override
        public void save(Reservation reservation) {
            reservations.put(reservation.getReservationId(), reservation);
        }

        @Override
        public Optional<Reservation> findById(UUID reservationId) {
            return Optional.ofNullable(reservations.get(reservationId));
        }

        @Override
        public void update(UUID reservationId, Reservation reservation) {
            reservations.put(reservationId, reservation);
        }

        @Override
        public List<Reservation> findAll() {
            return new ArrayList<>(reservations.values());
        }

        @Override
        public List<Reservation> findAllByUser(UUID userId) {
            return reservations.values().stream()
                    .filter(reservation -> Objects.equals(reservation.getUserId(), userId))
                    .toList();
        }
    }

    private static class StubTicketCategoryRepository extends TicketCategoryRepository {
        private final TicketCategory category;

        private StubTicketCategoryRepository(TicketCategory category) {
            super(null);
            this.category = category;
        }

        @Override
        public List<TicketCategory> findAllByEvent(UUID eventId) {
            return category.getEvent().getEventId().equals(eventId) ? List.of(category) : List.of();
        }

        @Override
        public Optional<TicketCategory> findById(UUID categoryId) {
            return category.getCategoryId().equals(categoryId) ? Optional.of(category) : Optional.empty();
        }

        @Override
        public void update(UUID categoryId, TicketCategory category) {
        }
    }

    private static class Fixture {
        private final ReservationService service;
        private final Event event;
        private final TicketCategory category;

        private Fixture(ReservationService service, Event event, TicketCategory category) {
            this.service = service;
            this.event = event;
            this.category = category;
        }
    }
}
