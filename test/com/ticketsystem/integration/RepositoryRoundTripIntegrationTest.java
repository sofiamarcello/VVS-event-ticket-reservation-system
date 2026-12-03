package com.ticketsystem.integration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.ticketsystem.model.Event;
import com.ticketsystem.model.EventType;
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
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * Integracion funcional (caja negra): cada repositorio guarda, recupera, actualiza y elimina
 * sus objetos en la base de datos y los datos leidos coinciden con los guardados.
 * Escenarios derivados del analisis de mutacion (PIT). Un solo assert por prueba.
 */
class RepositoryRoundTripIntegrationTest {

    private static final LocalDateTime DATE = LocalDateTime.of(2027, 6, 10, 20, 0);
    private static final double PRICE = 25.0;

    private DatabaseFixture db;
    private User organizer;
    private Event event;
    private TicketCategory category;

    @BeforeEach
    void setUp() throws SQLException {
        db = new DatabaseFixture();
        organizer = db.createUser("organizador");
        event = db.createEvent(organizer, DATE, EventType.CONCERT);
        category = db.createCategory(event, 10);
        db.commit();
    }

    @AfterEach
    void tearDown() throws SQLException {
        db.close();
    }

    // ---------------- Event ----------------

    private Event loadedEvent() {
        return db.eventRepository.findById(event.getEventId()).orElseThrow();
    }

    private void updateEvent(String name, LocalDateTime date, String location, EventType type) {
        db.eventRepository.update(event.getEventId(),
                new Event(event.getEventId(), name, date, location, type, organizer));
    }

    @Test
    void eventoRecuperadoConservaSuNombre() {
        assertEquals("Concierto", loadedEvent().getName());
    }

    @Test
    void eventoRecuperadoConservaSuUbicacion() {
        assertEquals("Madrid", loadedEvent().getLocation());
    }

    @Test
    void eventoActualizadoCambiaSuNombre() {
        updateEvent("Otro concierto", DATE, "Madrid", EventType.CONCERT);
        assertEquals("Otro concierto", loadedEvent().getName());
    }

    @Test
    void eventoActualizadoCambiaSuUbicacion() {
        updateEvent("Concierto", DATE, "Sevilla", EventType.CONCERT);
        assertEquals("Sevilla", loadedEvent().getLocation());
    }

    @Test
    void eventoActualizadoCambiaSuFecha() {
        LocalDateTime newDate = DATE.plusDays(3);
        updateEvent("Concierto", newDate, "Madrid", EventType.CONCERT);
        assertEquals(newDate, loadedEvent().getDate());
    }

    // Un valor por cada tipo del enumerado (el evento parte de CONCERT)
    @ParameterizedTest
    @EnumSource(EventType.class)
    void eventoActualizadoCambiaSuTipo(EventType type) {
        updateEvent("Concierto", DATE, "Madrid", type);
        assertEquals(type, loadedEvent().getType());
    }

    @Test
    void eventoEliminadoYaNoSePuedeRecuperar() {
        db.eventRepository.deleteById(event.getEventId());
        assertTrue(db.eventRepository.findById(event.getEventId()).isEmpty());
    }

    // ---------------- TicketCategory ----------------

    private TicketCategory loadedCategory() {
        return db.ticketCategoryRepository.findById(category.getCategoryId()).orElseThrow();
    }

    @Test
    void categoriaRecuperadaConservaSuNombre() {
        assertEquals("General", loadedCategory().getName());
    }

    @Test
    void categoriaRecuperadaConservaSuPrecio() {
        assertEquals(PRICE, loadedCategory().getPrice(), 0.0001);
    }

    // Entradas disponibles tras actualizar: agotadas (0), intermedia (5) y las iniciales (10)
    @ParameterizedTest
    @ValueSource(ints = {0, 5, 10})
    void categoriaActualizadaCambiaSusEntradasDisponibles(int tickets) {
        db.ticketCategoryRepository.update(category.getCategoryId(),
                new TicketCategory(category.getCategoryId(), "General", PRICE, tickets));
        assertEquals(tickets, loadedCategory().getAvailableTickets());
    }

    @Test
    void categoriaEliminadaYaNoSePuedeRecuperar() {
        db.ticketCategoryRepository.deleteById(category.getCategoryId());
        assertTrue(db.ticketCategoryRepository.findById(category.getCategoryId()).isEmpty());
    }

    @Test
    void findAllDevuelveTodasLasCategorias() {
        db.createCategory(event, 5);
        assertEquals(2, db.ticketCategoryRepository.findAll().size());
    }

    // ---------------- Reservation ----------------

    private Reservation saveReservation(int quantity) {
        Reservation reservation = new Reservation(event, category, quantity, organizer.getUserId());
        db.reservationRepository.save(reservation);
        return reservation;
    }

    private Reservation firstReservationOfUser() {
        return db.reservationRepository.findAllByUser(organizer.getUserId()).get(0);
    }

    // Cantidades: minima, intermedia y todo el stock
    @ParameterizedTest
    @ValueSource(ints = {1, 5, 10})
    void reservaRecuperadaConservaLaCantidad(int quantity) {
        saveReservation(quantity);
        assertEquals(quantity, firstReservationOfUser().getQuantity());
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 5, 10})
    void reservaRecuperadaCalculaElPrecioTotal(int quantity) {
        saveReservation(quantity);
        assertEquals(PRICE * quantity, firstReservationOfUser().getTotalPrice(), 0.0001);
    }

    @Test
    void reservaActualizadaCambiaSuEstado() {
        Reservation reservation = saveReservation(2);
        reservation.cancelReservation();
        db.reservationRepository.update(reservation.getReservationId(), reservation);
        assertEquals("CANCELLED", firstReservationOfUser().getStatus());
    }

    @Test
    void actualizarReservaInexistenteLanzaExcepcion() {
        Reservation reservation = saveReservation(2);
        assertThrows(RuntimeException.class,
                () -> db.reservationRepository.update(UUID.randomUUID(), reservation));
    }

    @Test
    void reservaEliminadaYaNoApareceParaElUsuario() {
        Reservation reservation = saveReservation(2);
        db.reservationRepository.deleteById(reservation.getReservationId());
        assertEquals(0, db.reservationRepository.findAllByUser(organizer.getUserId()).size());
    }

    // ---------------- User ----------------

    private User loadedUser() {
        return db.userRepository.findById(organizer.getUserId()).orElseThrow();
    }

    private void updateUser(String username, String password, String role) {
        db.userRepository.update(organizer.getUserId(),
                new User(organizer.getUserId(), username, password, role));
    }

    @Test
    void usuarioActualizadoCambiaSuNombre() {
        updateUser("nuevo", "secret", "USER");
        assertEquals("nuevo", loadedUser().getUsername());
    }

    @Test
    void usuarioActualizadoCambiaSuContrasena() {
        updateUser("organizador", "newpass", "USER");
        assertEquals("newpass", loadedUser().getPassword());
    }

    @Tag("known-bug")
    @Test
    void usuarioActualizadoCambiaSuRol() {
        updateUser("organizador", "secret", "ADMIN");
        assertEquals("ADMIN", loadedUser().getRole());
    }

    @Test
    void usuarioEliminadoYaNoSePuedeRecuperar() {
        db.userRepository.deleteById(organizer.getUserId());
        assertTrue(db.userRepository.findById(organizer.getUserId()).isEmpty());
    }
}