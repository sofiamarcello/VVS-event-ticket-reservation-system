package com.ticketsystem.integration;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;

import com.ticketsystem.model.Event;
import com.ticketsystem.model.Reservation;
import com.ticketsystem.model.TicketCategory;
import com.ticketsystem.model.User;

import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Integracion funcional (caja negra): cancelacion de reservas con servicios y
 * repositorios reales sobre H2. Un solo assert por prueba.
 */
class ReservationCancellationIntegrationTest {

    private static final int INITIAL_TICKETS = 10;
    private static final int RESERVED = 3;

    private DatabaseFixture db;
    private User user;
    private TicketCategory category;
    private Reservation reservation;

    @BeforeEach
    void setUp() throws SQLException {
        db = new DatabaseFixture();
        user = db.createUser("ana");
        Event event = db.createEvent(user, LocalDateTime.of(2027, 6, 10, 20, 0));
        category = db.createCategory(event, INITIAL_TICKETS);
        db.commit();
        reservation = db.reservationService.createReservation(
                event.getEventId(), category.getCategoryId(), RESERVED, user.getUserId());
    }

    @AfterEach
    void tearDown() throws SQLException {
        db.close();
    }

    private int availableInDatabase() {
        return db.ticketCategoryRepository
                .findById(category.getCategoryId()).orElseThrow().getAvailableTickets();
    }

    @Test
    void cancelarReservaDevuelveLasEntradas() {
        db.reservationService.cancelReservation(reservation.getReservationId());
        assertEquals(INITIAL_TICKETS, availableInDatabase());
    }

    @Test
    void cancelarDosVecesNoDevuelveEntradasDeMas() {
        db.reservationService.cancelReservation(reservation.getReservationId());
        db.reservationService.cancelReservation(reservation.getReservationId());
        assertEquals(INITIAL_TICKETS, availableInDatabase());
    }

    @Test
    void cancelarReservaCambiaSuEstadoACancelled() {
        db.reservationService.cancelReservation(reservation.getReservationId());
        String status = db.reservationService
                .getReservationsByUserId(user.getUserId()).get(0).getStatus();
        assertEquals("CANCELLED", status);
    }

    @Test
    void cancelarReservaInexistenteNoLanzaExcepcion() {
        assertDoesNotThrow(() -> db.reservationService.cancelReservation(UUID.randomUUID()));
    }
}