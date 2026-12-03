package com.ticketsystem.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import com.ticketsystem.model.Event;
import com.ticketsystem.model.EventType;
import com.ticketsystem.model.Reservation;
import com.ticketsystem.model.TicketCategory;
import com.ticketsystem.model.User;

class UserTest {
    @Test
    void managesProfileAndSeparatesCurrentFromPastReservations() {
        User user = new User("alice", "secret", "USER");
        Event currentEvent = event(LocalDateTime.now().plusDays(1));
        Event pastEvent = event(LocalDateTime.now().minusDays(1));
        Reservation currentReservation = new Reservation(currentEvent,
                new TicketCategory("Current", currentEvent, 20.0, 1), 1, user.getUserId());
        Reservation pastReservation = new Reservation(pastEvent,
                new TicketCategory("Past", pastEvent, 10.0, 1), 1, user.getUserId());

        user.addReservation(currentReservation);
        user.addReservation(pastReservation);
        assertEquals(2, user.getReservations().size());
        assertEquals(1, user.getCurrentReservations().size());
        assertEquals(currentReservation, user.getCurrentReservations().getFirst());
        assertEquals(1, user.getPastReservations().size());
        assertEquals(pastReservation, user.getPastReservations().getFirst());
        user.getReservations().clear();
        assertEquals(2, user.getReservations().size());

        user.setUsername("alice-updated");
        user.setPassword("new-secret");
        user.setRole("FIRM");
        assertEquals("alice-updated", user.getUsername());
        assertEquals("new-secret", user.getPassword());
        assertEquals("FIRM", user.getRole());
        assertTrue(user.verifyPassword("new-secret"));
        assertFalse(user.verifyPassword("secret"));
        assertEquals(user.getUserId() + ",alice-updated,FIRM", user.toString());

        UUID persistedId = UUID.randomUUID();
        User persistedUser = new User(persistedId, "persisted", "password", "USER");
        assertEquals(persistedId, persistedUser.getUserId());
        assertEquals("persisted", persistedUser.getUsername());
        assertEquals("password", persistedUser.getPassword());
        assertEquals("USER", persistedUser.getRole());
    }

    private Event event(LocalDateTime date) {
        return new Event(UUID.randomUUID(), "Sample Event", date, "Coruña",
                EventType.CONCERT, new User("organizer", "password", "FIRM"));
    }
}
