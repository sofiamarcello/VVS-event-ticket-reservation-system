package com.ticketsystem.integration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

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
 * Integracion funcional (caja negra): ReservationService + EventService + repositorios
 * reales sobre H2. Escenarios de creacion de reservas. Un solo assert por prueba.
 */
class ReservationCreationIntegrationTest {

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

    // Particion valida: minimo, valor intermedio y maximo disponible (valores limite)
    @ParameterizedTest
    @ValueSource(ints = {1, 5, 10})
    void reservaValidaDescuentaEntradasDisponibles(int quantity) {
        reserve(quantity);
        int available = db.ticketCategoryRepository
                .findById(category.getCategoryId()).orElseThrow().getAvailableTickets();
        assertEquals(INITIAL_TICKETS - quantity, available);
    }

    // Particion invalida: mas entradas de las disponibles (limite superior + 1 y valor grande)
    @ParameterizedTest
    @ValueSource(ints = {11, 100})
    void reservaConMasEntradasDeLasDisponiblesSeRechaza(int quantity) {
        assertThrows(IllegalArgumentException.class, () -> reserve(quantity));
    }

    // Particion invalida: cantidad no positiva (limite inferior - 1 y cero)
    @ParameterizedTest
    @ValueSource(ints = {0, -1})
    void reservaConCantidadNoPositivaSeRechaza(int quantity) {
        assertThrows(IllegalArgumentException.class, () -> reserve(quantity));
    }

    @Test
    void reservaCreadaTieneEstadoConfirmed() {
        assertEquals("CONFIRMED", reserve(2).getStatus());
    }

    @Test
    void reservaCreadaApareceEnLasReservasDelUsuario() {
        reserve(2);
        assertEquals(1, db.reservationService.getReservationsByUserId(user.getUserId()).size());
    }

    @Tag("known-bug")
    @Test
    void reservaCreadaSePuedeRecuperarPorSuIdentificador() {
        Reservation created = reserve(2);
        assertNotNull(db.reservationService.getReservationById(created.getReservationId()));
    }

    @Tag("known-bug")
    @Test
    void todasLasReservasIncluyenLaReservaCreada() {
        reserve(2);
        assertEquals(1, db.reservationService.getAllReservations().size());
    }

    @Test
    void reservaSobreEventoInexistenteSeRechaza() {
        assertThrows(IllegalArgumentException.class, () ->
                db.reservationService.createReservation(
                        UUID.randomUUID(), category.getCategoryId(), 1, user.getUserId()));
    }

    @Test
    void reservaSobreCategoriaInexistenteSeRechaza() {
        assertThrows(IllegalArgumentException.class, () ->
                db.reservationService.createReservation(
                        event.getEventId(), UUID.randomUUID(), 1, user.getUserId()));
    }

    @Tag("known-bug")
    @Test
    void reservaConCategoriaDeOtroEventoSeRechaza() {
        Event otherEvent = db.createEvent(user, LocalDateTime.of(2027, 7, 1, 20, 0));
        assertThrows(IllegalArgumentException.class, () ->
                db.reservationService.createReservation(
                        otherEvent.getEventId(), category.getCategoryId(), 1, user.getUserId()));
    }

    @Tag("known-bug")
    @Test
    void descuentoDeEntradasQuedaConfirmadoEnLaBaseDeDatos() throws SQLException {
        reserve(3);
        assertEquals(INITIAL_TICKETS - 3,
                db.availableTicketsSeenByAnotherConnection(category.getCategoryId()));
    }
}