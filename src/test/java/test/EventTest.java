package test;

import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Assertions;

import com.ticketsystem.model.Event;
import com.ticketsystem.model.EventType;
import com.ticketsystem.model.User;

import net.jqwik.api.ForAll;
import net.jqwik.api.Property;
import net.jqwik.api.constraints.IntRange;

class EventTest {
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
