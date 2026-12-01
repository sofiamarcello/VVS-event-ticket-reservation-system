package test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import com.ticketsystem.model.Event;
import com.ticketsystem.model.EventType;
import com.ticketsystem.model.TicketCategory;
import com.ticketsystem.model.User;

import etm.core.monitor.EtmMonitor;
import etm.core.monitor.EtmPoint;
import etm.core.monitor.FlatMonitor;
import net.jqwik.api.ForAll;
import net.jqwik.api.Property;
import net.jqwik.api.constraints.IntRange;

class EventTest {
    /// Probas unitarias: dinámicas funcionais de caixa negra
    /// removesTicketCategoryById, constructorRejectsPastDates e constructorPreservesFutureDates.
    /// O defecto detectado con SpotBugs proba-se aquí como regresión do comportamento público.
    @Test
    void removesTicketCategoryById() {
        Event event = new Event("Sample Event", LocalDateTime.now().plusDays(1), "Coruña",
                EventType.CONCERT, new User("organizer", "password", "organizer"));
        TicketCategory category = new TicketCategory("Standard", event, 20.0, 10);
        event.addTicketCategory(category);

        assertTrue(event.removeTicketCategory(category.getCategoryId()));
        assertTrue(event.getCategories().isEmpty());
    }

    @Property(tries = 250)
    void constructorRejectsPastDates(@ForAll @IntRange(min = 1, max = 36500) int daysInPast) {
        LocalDateTime pastDate = LocalDateTime.now().minusDays(daysInPast);
        User organizer = new User("organizer", "password", "organizer");

        assertThrows(IllegalArgumentException.class,
                () -> new Event("Sample Event", pastDate, "Coruña", EventType.CONCERT, organizer));
    }

    @Property(tries = 250)
    void constructorPreservesFutureDates(@ForAll @IntRange(min = 1, max = 36500) int daysInFuture) {
        LocalDateTime futureDate = LocalDateTime.now().plusDays(daysInFuture);
        User organizer = new User("organizer", "password", "organizer");
        Event event = new Event("Sample Event", futureDate, "Coruña", EventType.CONCERT, organizer);

        Assertions.assertEquals(futureDate, event.getDate());
    }

    /// Probas unitarias: dinámicas non funcionais de caixa branca
    @Test
    void filtersTenThousandTicketCategoriesWithinOneSecond() {
        int categoryCount = 10_000;
        Event event = new Event("Sample Event", LocalDateTime.now().plusDays(1), "Coruña",
                EventType.CONCERT, new User("organizer", "password", "organizer"));
        for (int i = 0; i < categoryCount; i++) {
            int availableTickets = i % 2 == 0 ? 1 : 0;
            event.addTicketCategory(new TicketCategory("Category " + i, event, 20.0, availableTickets));
        }

        event.getAvailableTickets();
        EtmMonitor monitor = new FlatMonitor();
        monitor.start();
        int availableCategoryCount;
        double elapsedMillis;
        try {
            EtmPoint measurement = monitor.createPoint("Event.getAvailableTickets");
            try {
                availableCategoryCount = event.getAvailableTickets().size();
            } finally {
                measurement.collect();
            }
            elapsedMillis = measurement.getTransactionTime();
        } finally {
            monitor.stop();
        }

        assertEquals(categoryCount / 2, availableCategoryCount);
        assertTrue(elapsedMillis < 1_000.0,
                () -> "Filtering " + categoryCount + " categories took " + elapsedMillis + " ms");
    }
}
