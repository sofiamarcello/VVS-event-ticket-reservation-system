package test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import com.ticketsystem.model.Event;
import com.ticketsystem.model.EventType;
import com.ticketsystem.model.TicketCategory;
import com.ticketsystem.model.User;
import com.ticketsystem.repository.EventRepository;
import com.ticketsystem.service.EventService;

import etm.core.monitor.EtmMonitor;
import etm.core.monitor.EtmPoint;
import etm.core.monitor.FlatMonitor;

class EventServiceTest {
    /// Probas de integración: dinámicas non funcionais de caixa branca
    @Test
    void retrievesAvailableTicketsForTenThousandCategoriesWithinOneSecond() {
        int categoryCount = 10_000;
        Event event = new Event("Sample Event", LocalDateTime.now().plusDays(1), "Coruña",
                EventType.CONCERT, new User("organizer", "password", "organizer"));
        for (int i = 0; i < categoryCount; i++) {
            int availableTickets = i % 2 == 0 ? 1 : 0;
            event.addTicketCategory(new TicketCategory("Category " + i, event, 20.0, availableTickets));
        }

        EventService service = new EventService(new InMemoryEventRepository(event));
        service.getAvailableTicketsForEvent(event.getEventId());
        EtmMonitor monitor = new FlatMonitor();
        monitor.start();
        int availableCategoryCount;
        double elapsedMillis;
        try {
            EtmPoint measurement = monitor.createPoint("EventService.getAvailableTicketsForEvent");
            try {
                availableCategoryCount = service.getAvailableTicketsForEvent(event.getEventId()).size();
            } finally {
                measurement.collect();
            }
            elapsedMillis = measurement.getTransactionTime();
        } finally {
            monitor.stop();
        }

        assertEquals(categoryCount / 2, availableCategoryCount);
        assertTrue(elapsedMillis < 1_000.0,
                () -> "Retrieving " + categoryCount + " categories through EventService took "
                        + elapsedMillis + " ms");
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
}
