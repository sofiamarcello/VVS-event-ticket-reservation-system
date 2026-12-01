package test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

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
            super(null);
            this.event = event;
        }

        @Override
        public Event getEventById(UUID eventId) {
            return event.getEventId().equals(eventId) ? event : null;
        }
    }

    private static class StubReservationRepository extends ReservationRepository {
        private Reservation reservation;

        private StubReservationRepository() {
            super(null, null);
        }

        @Override
        public void save(Reservation reservation) {
            this.reservation = reservation;
        }

        @Override
        public Optional<Reservation> findById(UUID reservationId) {
            if (reservation != null && reservation.getReservationId().equals(reservationId)) {
                return Optional.of(reservation);
            }
            return Optional.empty();
        }

        @Override
        public void update(UUID reservationId, Reservation reservation) {
            this.reservation = reservation;
        }
    }

    private static class StubTicketCategoryRepository extends TicketCategoryRepository {
        private final TicketCategory category;

        private StubTicketCategoryRepository(TicketCategory category) {
            super(null);
            this.category = category;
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
