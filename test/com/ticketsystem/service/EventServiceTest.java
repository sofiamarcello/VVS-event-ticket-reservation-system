package com.ticketsystem.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import com.ticketsystem.model.Event;
import com.ticketsystem.model.EventType;
import com.ticketsystem.model.TicketCategory;
import com.ticketsystem.model.User;
import com.ticketsystem.repository.EventRepository;
import com.ticketsystem.repository.TicketCategoryRepository;

import etm.core.monitor.EtmMonitor;
import etm.core.monitor.EtmPoint;
import etm.core.monitor.FlatMonitor;

class EventServiceTest {
    /// Probas de integración: dinámicas funcionais de caixa negra (servizo + repositorio en memoria).
    @Test
    void delegatesEventOperationsToRepository() {
        User organizer = new User("organizer", "password", "FIRM");
        LocalDateTime eventDate = LocalDateTime.now().plusDays(1);
        Event first = new Event("First Event", eventDate, "Coruña", EventType.CONCERT, organizer);
        Event second = new Event("Second Event", eventDate.plusDays(2), "Lisbon",
                EventType.THEATRE, organizer);
        InMemoryEventRepository repository = new InMemoryEventRepository(first);
        EventService service = new EventService(repository, new InMemoryTicketCategoryRepository(first));

        service.addEvent(second);
        assertEquals(2, service.getAllEvents().size());
        assertEquals(first, service.getEventById(first.getEventId()));
        assertNull(service.getEventById(UUID.randomUUID()));
        assertEquals(2, service.searchEventsByTimeInterval(eventDate, eventDate.plusDays(3)).size());
        assertEquals(2, service.getEventsByOrganizer(organizer.getUserId()).size());
        assertTrue(service.getEventsByOrganizer(UUID.randomUUID()).isEmpty());
        assertTrue(service.getAvailableTicketsForEvent(UUID.randomUUID()).isEmpty());

        service.removeEvent(first.getEventId());
        assertEquals(List.of(second), service.getAllEvents());
    }

    /// Probas de integración: dinámicas non funcionais de caixa branca (JETM).
    @Test
    void retrievesAvailableTicketsForTenThousandCategoriesWithinOneSecond() {
        int categoryCount = 10_000;
        Event event = new Event("Sample Event", LocalDateTime.now().plusDays(1), "Coruña",
                EventType.CONCERT, new User("organizer", "password", "organizer"));
        for (int i = 0; i < categoryCount; i++) {
            int availableTickets = i % 2 == 0 ? 1 : 0;
            event.addTicketCategory(new TicketCategory("Category " + i, event, 20.0, availableTickets));
        }

        EventService service = new EventService(new InMemoryEventRepository(event),
                new InMemoryTicketCategoryRepository(event));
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
        private final List<Event> events = new ArrayList<>();

        private InMemoryEventRepository(Event event) {
            super(null, null);
            events.add(event);
        }

        @Override
        public void save(Event event) {
            events.add(event);
        }

        @Override
        public Optional<Event> findById(UUID eventId) {
            return events.stream()
                    .filter(event -> event.getEventId().equals(eventId))
                    .findFirst();
        }

        @Override
        public List<Event> findAll() {
            return new ArrayList<>(events);
        }

        @Override
        public void deleteById(UUID eventId) {
            events.removeIf(event -> event.getEventId().equals(eventId));
        }

        @Override
        public List<Event> findEventsByTimeInterval(LocalDateTime start, LocalDateTime end) {
            return events.stream()
                    .filter(event -> !event.getDate().isBefore(start) && !event.getDate().isAfter(end))
                    .toList();
        }

        @Override
        public List<Event> findEventsByOrganizer(UUID organizerId) {
            return events.stream()
                    .filter(event -> event.getOrganizer().getUserId().equals(organizerId))
                    .toList();
        }
    }

    private static class InMemoryTicketCategoryRepository extends TicketCategoryRepository {
        private final List<TicketCategory> categories;

        private InMemoryTicketCategoryRepository(Event event) {
            super(null);
            categories = new ArrayList<>(event.getCategories());
        }

        @Override
        public List<TicketCategory> findAllByEvent(UUID eventId) {
            return categories.stream()
                    .filter(category -> category.getEvent().getEventId().equals(eventId))
                    .toList();
        }
    }
}
