package com.ticketsystem;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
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
import com.ticketsystem.service.EventService;
import com.ticketsystem.service.ReservationService;

import etm.core.monitor.EtmMonitor;
import etm.core.monitor.EtmPoint;
import etm.core.monitor.FlatMonitor;

class TicketReservationSystemTest {
    private static final int RESERVATION_COUNT = 1_000;

    /// Probas de sistema: dinámicas non funcionais de caixa branca (JETM; fluxo con repositorios en memoria).
    /// Inclúe os escenarios de creación e de reserva/cancelación.
    @Test
    void completesOneThousandReservationAndCancellationCyclesWithinOneSecond() {
        SystemFixture fixture = fixture(RESERVATION_COUNT);

        double elapsedMillis = measure("TicketReservationSystem.reserveAndCancel", () -> {
            for (int i = 0; i < RESERVATION_COUNT; i++) {
                Reservation reservation = fixture.service.createReservation(
                        fixture.event.getEventId(), fixture.category.getCategoryId(), 1, null);
                fixture.service.cancelReservation(reservation.getReservationId());
            }
        });

        assertEquals(RESERVATION_COUNT, fixture.reservationRepository.size());
        assertEquals(RESERVATION_COUNT, fixture.category.getAvailableTickets());
        assertCompletesWithinOneSecond(elapsedMillis, "reservation and cancellation cycles");
    }

    @Test
    void createsOneThousandReservationsWithinOneSecond() {
        SystemFixture fixture = fixture(RESERVATION_COUNT);

        double elapsedMillis = measure("TicketReservationSystem.createReservations", () -> {
            for (int i = 0; i < RESERVATION_COUNT; i++) {
                fixture.service.createReservation(
                        fixture.event.getEventId(), fixture.category.getCategoryId(), 1, null);
            }
        });

        assertEquals(RESERVATION_COUNT, fixture.reservationRepository.size());
        assertEquals(0, fixture.category.getAvailableTickets());
        assertCompletesWithinOneSecond(elapsedMillis, "reservation creation");
    }

    private SystemFixture fixture(int availableTickets) {
        Event event = new Event("Sample Event", LocalDateTime.now().plusDays(1), "Coruña",
                EventType.CONCERT, new User("organizer", "password", "organizer"));
        TicketCategory category = new TicketCategory("Standard", event, 20.0, availableTickets);
        InMemoryEventRepository eventRepository = new InMemoryEventRepository(event);
        InMemoryReservationRepository reservationRepository = new InMemoryReservationRepository();
        InMemoryTicketCategoryRepository ticketCategoryRepository =
                new InMemoryTicketCategoryRepository(category);
        ReservationService service = new ReservationService(
                new EventService(eventRepository, ticketCategoryRepository),
                reservationRepository, ticketCategoryRepository);

        return new SystemFixture(service, event, category, reservationRepository);
    }

    private double measure(String measurementName, Runnable operation) {
        EtmMonitor monitor = new FlatMonitor();
        monitor.start();
        try {
            EtmPoint measurement = monitor.createPoint(measurementName);
            try {
                operation.run();
            } finally {
                measurement.collect();
            }
            return measurement.getTransactionTime();
        } finally {
            monitor.stop();
        }
    }

    private void assertCompletesWithinOneSecond(double elapsedMillis, String operationName) {
        assertTrue(elapsedMillis < 1_000.0,
                () -> operationName + " took " + elapsedMillis + " ms");
    }

    private static class InMemoryEventRepository extends EventRepository {
        private final Event event;

        private InMemoryEventRepository(Event event) {
            super(null, null);
            this.event = event;
        }

        @Override
        public Optional<Event> findById(UUID eventId) {
            return event.getEventId().equals(eventId) ? Optional.of(event) : Optional.empty();
        }
    }

    private static class InMemoryReservationRepository extends ReservationRepository {
        private final Map<UUID, Reservation> reservations = new HashMap<>();

        private InMemoryReservationRepository() {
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

        private int size() {
            return reservations.size();
        }
    }

    private static class InMemoryTicketCategoryRepository extends TicketCategoryRepository {
        private final TicketCategory category;

        private InMemoryTicketCategoryRepository(TicketCategory category) {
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
        public void update(UUID categoryId, TicketCategory updatedCategory) {
            if (category.getCategoryId().equals(categoryId)) {
                category.updateAvailability(updatedCategory.getAvailableTickets());
            }
        }
    }

    private static class SystemFixture {
        private final ReservationService service;
        private final Event event;
        private final TicketCategory category;
        private final InMemoryReservationRepository reservationRepository;

        private SystemFixture(ReservationService service, Event event, TicketCategory category,
                InMemoryReservationRepository reservationRepository) {
            this.service = service;
            this.event = event;
            this.category = category;
            this.reservationRepository = reservationRepository;
        }
    }
}
