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
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * Integracion funcional (caja negra): cancelacion de reservas con servicios y
 * repositorios reales sobre H2. Un solo assert por prueba.
 */
class ReservationCancellationIntegrationTest {

    private static final int INITIAL_TICKETS = 10;

    private DatabaseFixture db;
    private User user;
    private Event event;
    private TicketCategory category;

    @BeforeEach
    void setUp() throws SQLException {
        db = new DatabaseFixture();
        user = db.createUser("ana");
        event = db.createEvent(user, LocalDateTime.of(2027, 6, 10, 20, 0));
        category = db.createCategory(event, INITIAL_TICKETS);
        db.commit();
    }

    @AfterEach
    void tearDown() throws SQLException {
        db.close();
    }

    private Reservation reserve(int quantity) {
        return db.reservationService.createReservation(
                event.getEventId(), category.getCategoryId(), quantity, user.getUserId());
    }

    private int availableInDatabase() {
        return db.ticketCategoryRepository
                .findById(category.getCategoryId()).orElseThrow().getAvailableTickets();
    }

    // Cantidad reservada: minimo (1), intermedia (3) y todo el stock (10, valor limite)
    @Tag("known-bug")
    @ParameterizedTest
    @ValueSource(ints = {1, 3, 10})
    void cancelarReservaDevuelveLasEntradas(int quantity) {
        Reservation reservation = reserve(quantity);
        db.reservationService.cancelReservation(reservation.getReservationId());
        assertEquals(INITIAL_TICKETS, availableInDatabase());
    }

    @Tag("known-bug")
    @Test
    void cancelarDosVecesNoDevuelveEntradasDeMas() {
        Reservation reservation = reserve(3);
        db.reservationService.cancelReservation(reservation.getReservationId());
        db.reservationService.cancelReservation(reservation.getReservationId());
        assertEquals(INITIAL_TICKETS, availableInDatabase());
    }

    @Tag("known-bug")
    @Test
    void cancelarReservaCambiaSuEstadoACancelled() {
        Reservation reservation = reserve(3);
        db.reservationService.cancelReservation(reservation.getReservationId());
        String status = db.reservationService
                .getReservationsByUserId(user.getUserId()).get(0).getStatus();
        assertEquals("CANCELLED", status);
    }

    @Tag("known-bug")
    @Test
    void cancelarUnaReservaNoAfectaALasOtras() {
        Reservation first = reserve(2);
        reserve(3);
        db.reservationService.cancelReservation(first.getReservationId());
        assertEquals(INITIAL_TICKETS - 3, availableInDatabase());
    }

    @Test
    void cancelarReservaInexistenteNoLanzaExcepcion() {
        assertDoesNotThrow(() -> db.reservationService.cancelReservation(UUID.randomUUID()));
    }
}