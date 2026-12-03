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

import net.jqwik.api.ForAll;
import net.jqwik.api.Property;
import net.jqwik.api.constraints.IntRange;

class ReservationTest {
    /// Probas unitarias: dinámicas funcionais de caixa negra (jqwik):
    /// todas as propiedades de cancelación e cálculo de prezo desta clase.
    @Property(tries = 250)
    void cancellationRestoresReservedTickets(
            @ForAll @IntRange(min = 1, max = 1000) int available,
            @ForAll @IntRange(min = 1, max = 1000) int quantitySeed) {
        int quantity = 1 + (quantitySeed - 1) % available;
        TicketCategory category = new TicketCategory(UUID.randomUUID(), "Standard", 20.0, available);
        category.reserveTickets(quantity);
        Reservation reservation = reservation(category, quantity);
        reservation.cancelReservation();

        assertEquals(available, category.getAvailableTickets());
    }

    @Property(tries = 250)
    void repeatedCancellationDoesNotRestoreTicketsTwice(
            @ForAll @IntRange(min = 1, max = 1000) int available,
            @ForAll @IntRange(min = 1, max = 1000) int quantitySeed) {
        int quantity = 1 + (quantitySeed - 1) % available;
        TicketCategory category = new TicketCategory(UUID.randomUUID(), "Standard", 20.0, available);
        category.reserveTickets(quantity);
        Reservation reservation = reservation(category, quantity);
        reservation.cancelReservation();
        reservation.cancelReservation();

        assertEquals(available, category.getAvailableTickets());
    }

    @Property(tries = 250)
    void totalPriceIsPriceTimesQuantity(
            @ForAll @IntRange(min = 0, max = 100000) int priceCents,
            @ForAll @IntRange(min = 1, max = 1000) int quantity) {
        double price = priceCents / 100.0;
        TicketCategory category = new TicketCategory(UUID.randomUUID(), "Standard", price, quantity);
        Reservation reservation = reservation(category, quantity);

        assertEquals(price * quantity, reservation.getTotalPrice());
    }

    @Property(tries = 250)
    void firstCancellationReturnsTrue(@ForAll @IntRange(min = 1, max = 1000) int quantity) {
        Reservation reservation = reservation(new TicketCategory(UUID.randomUUID(), "Standard", 20.0, 0), quantity);

        assertTrue(reservation.cancelReservation());
    }

    @Property(tries = 250)
    void cancellationAfterAlreadyCancelledReturnsFalse(
            @ForAll @IntRange(min = 1, max = 1000) int quantity) {
        Reservation reservation = reservation(new TicketCategory(UUID.randomUUID(), "Standard", 20.0, 0), quantity);
        reservation.cancelReservation();

        assertFalse(reservation.cancelReservation());
    }

    @Test
    void persistedReservationExposesItsValuesAndFormattedNumber() {
        UUID reservationId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        Event event = new Event(UUID.randomUUID(), "Sample Event", LocalDateTime.now().plusDays(1),
                "Coruña", EventType.CONCERT, new User("organizer", "password", "organizer"));
        TicketCategory category = new TicketCategory(UUID.randomUUID(), "Standard", 20.0, 5);
        LocalDateTime reservationDate = LocalDateTime.now().minusMinutes(1);
        Reservation reservation = new Reservation(reservationId, event, category, 2,
                reservationDate, "CONFIRMED", userId);

        assertEquals(reservationId, reservation.getReservationId());
        assertEquals(event, reservation.getEvent());
        assertEquals(category, reservation.getCategory());
        assertEquals(2, reservation.getQuantity());
        assertEquals(reservationDate, reservation.getReservationDate());
        assertEquals("CONFIRMED", reservation.getStatus());
        assertEquals(userId, reservation.getUserId());
        assertEquals(reservationId.toString().substring(0, 8).toUpperCase(),
                reservation.generateReservationNumber());
    }

    private Reservation reservation(TicketCategory category, int quantity) {
        Event event = new Event("Sample Event", LocalDateTime.now().plusDays(1), "Coruña",
                EventType.CONCERT, new User("organizer", "password", "organizer"));
        return new Reservation(event, category, quantity, null);
    }
}
