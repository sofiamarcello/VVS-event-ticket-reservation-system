package com.ticketsystem.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import com.ticketsystem.model.Event;
import com.ticketsystem.model.EventType;
import com.ticketsystem.model.TicketCategory;
import com.ticketsystem.model.User;

import net.jqwik.api.Arbitraries;
import net.jqwik.api.Arbitrary;
import net.jqwik.api.ForAll;
import net.jqwik.api.Provide;
import net.jqwik.api.Property;
import net.jqwik.api.constraints.IntRange;

class TicketCategoryTest {
    /// Probas unitarias: dinámicas funcionais de caixa negra (JUnit/jqwik):
    /// todas as probas de validación, reserva e dispoñibilidade desta clase.
    @Property(tries = 250)
    void constructorRejectsNegativePrices(@ForAll @IntRange(min = 1, max = 100000) int negativePriceCents) {
        double price = -negativePriceCents / 100.0;

        assertThrows(IllegalArgumentException.class,
                () -> new TicketCategory(UUID.randomUUID(), "Standard", price));
    }

    @Property(tries = 250)
    void constructorRejectsNegativeAvailability(@ForAll @IntRange(min = 1, max = 10000) int negativeTickets) {
        assertThrows(IllegalArgumentException.class,
                () -> new TicketCategory(UUID.randomUUID(), "Standard", 20.0, -negativeTickets));
    }

    @Property(tries = 250)
    void updatePriceRejectsNegativeValues(@ForAll @IntRange(min = 1, max = 100000) int negativePriceCents) {
        TicketCategory category = new TicketCategory(UUID.randomUUID(), "Standard", 20.0, 10);

        assertThrows(IllegalArgumentException.class, () -> category.updatePrice(-negativePriceCents / 100.0));
    }

    @Property(tries = 250)
    void updateAvailabilityRejectsNegativeValues(@ForAll @IntRange(min = 1, max = 10000) int negativeTickets) {
        TicketCategory category = new TicketCategory(UUID.randomUUID(), "Standard", 20.0, 10);

        assertThrows(IllegalArgumentException.class, () -> category.updateAvailability(-negativeTickets));
    }

    @Test
    void reserveTicketsRejectsZeroQuantity() {
        TicketCategory category = new TicketCategory(UUID.randomUUID(), "Standard", 20.0, 10);

        assertThrows(IllegalArgumentException.class, () -> category.reserveTickets(0));
    }

    @Property(tries = 250)
    void reserveTicketsRejectsNegativeQuantity(@ForAll @IntRange(min = 1, max = 1000) int quantity) {
        TicketCategory category = new TicketCategory(UUID.randomUUID(), "Standard", 20.0, 10);

        assertThrows(IllegalArgumentException.class, () -> category.reserveTickets(-quantity));
    }

    @Property(tries = 250)
    void reserveTicketsRejectsQuantityAboveAvailability(
            @ForAll @IntRange(min = 0, max = 1000) int available,
            @ForAll @IntRange(min = 1, max = 1000) int excess) {
        TicketCategory category = new TicketCategory(UUID.randomUUID(), "Standard", 20.0, available);

        assertFalse(category.reserveTickets(available + excess));
    }

    @Property(tries = 250)
    void rejectedReservationDoesNotChangeAvailability(
            @ForAll @IntRange(min = 0, max = 1000) int available,
            @ForAll @IntRange(min = 1, max = 1000) int excess) {
        TicketCategory category = new TicketCategory(UUID.randomUUID(), "Standard", 20.0, available);
        category.reserveTickets(available + excess);

        assertEquals(available, category.getAvailableTickets());
    }

    @Property(tries = 250)
    void reservingAnyPositiveSequenceNeverMakesAvailabilityNegative(
            @ForAll @IntRange(min = 0, max = 1000) int available,
            @ForAll("reservationAttempts") List<Integer> attempts) {
        TicketCategory category = new TicketCategory(UUID.randomUUID(), "Standard", 20.0, available);
        attempts.forEach(category::reserveTickets);

        assertTrue(category.getAvailableTickets() >= 0);
    }

    @Provide
    Arbitrary<List<Integer>> reservationAttempts() {
        return Arbitraries.integers().between(1, 1000).list().ofMinSize(1).ofMaxSize(100);
    }

    @Property(tries = 250)
    void successfulReservationReducesAvailabilityByQuantity(
            @ForAll @IntRange(min = 1, max = 1000) int available,
            @ForAll @IntRange(min = 1, max = 1000) int quantitySeed) {
        int quantity = 1 + (quantitySeed - 1) % available;
        TicketCategory category = new TicketCategory(UUID.randomUUID(), "Standard", 20.0, available);
        category.reserveTickets(quantity);

        assertEquals(available - quantity, category.getAvailableTickets());
    }

    @Test
    void settersAndUpdatesExposeCurrentCategoryValues() {
        Event event = new Event("Sample Event", LocalDateTime.now().plusDays(1), "Coruña",
                EventType.CONCERT, new User("organizer", "password", "organizer"));
        TicketCategory category = new TicketCategory(UUID.randomUUID(), "Standard", 20.0);
        category.setEvent(event);
        category.setName("VIP");
        category.updatePrice(50.0);
        category.updateAvailability(12);

        assertEquals(event, category.getEvent());
        assertEquals("VIP", category.getName());
        assertEquals(50.0, category.getPrice());
        assertEquals(12, category.getAvailableTickets());
    }
}
