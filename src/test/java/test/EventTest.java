package test;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import com.ticketsystem.model.Event;
import com.ticketsystem.model.EventType;
import com.ticketsystem.model.TicketCategory;
import com.ticketsystem.model.User;

import net.jqwik.api.ForAll;
import net.jqwik.api.Property;
import net.jqwik.api.constraints.IntRange;

class EventTest {
    ///
    /// Creado despues de aplicación de SpotBugs encontrar un bug en el método removeTicketCategory de la clase Event.
    /// 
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
}
