package com.ticketsystem.integration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.ticketsystem.model.Event;
import com.ticketsystem.model.EventType;
import com.ticketsystem.model.User;

import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * Integracion funcional (caja negra): EventService + EventRepository + UserRepository
 * + TicketCategoryRepository reales sobre H2. Un solo assert por prueba.
 */
class EventServiceIntegrationTest {

    private static final LocalDateTime BASE = LocalDateTime.of(2027, 6, 10, 12, 0);

    private DatabaseFixture db;
    private User organizer;

    @BeforeEach
    void setUp() throws SQLException {
        db = new DatabaseFixture();
        organizer = db.createUser("organizador1");
    }

    @AfterEach
    void tearDown() throws SQLException {
        db.close();
    }

    private Event newEvent(User owner, LocalDateTime date) {
        return new Event("Partido", date, "Valencia", EventType.SPORTS, owner);
    }

    @Test
    void eventoAnadidoPorElServicioSePuedeRecuperarPorId() {
        Event event = newEvent(organizer, BASE);
        db.eventService.addEvent(event);
        assertEquals(event.getName(), db.eventService.getEventById(event.getEventId()).getName());
    }

    @Test
    void eventoInexistenteDevuelveNull() {
        assertNull(db.eventService.getEventById(UUID.randomUUID()));
    }

    @Test
    void eventoEliminadoYaNoSePuedeRecuperar() {
        Event event = newEvent(organizer, BASE);
        db.eventService.addEvent(event);
        db.eventService.removeEvent(event.getEventId());
        assertNull(db.eventService.getEventById(event.getEventId()));
    }

    // Numero de eventos: ninguno, uno y varios
    @ParameterizedTest
    @ValueSource(ints = {0, 1, 5})
    void getAllEventsDevuelveTodosLosEventosAnadidos(int count) {
        for (int i = 0; i < count; i++) {
            db.eventService.addEvent(newEvent(organizer, BASE.plusDays(i)));
        }
        assertEquals(count, db.eventService.getAllEvents().size());
    }

    // Eventos propios del organizador: ninguno, uno y varios (otro organizador tiene 2)
    @ParameterizedTest
    @ValueSource(ints = {0, 1, 3})
    void getEventsByOrganizerSoloDevuelveLosDelOrganizador(int ownEvents) {
        User other = db.createUser("organizador2");
        for (int i = 0; i < ownEvents; i++) {
            db.eventService.addEvent(newEvent(organizer, BASE.plusDays(i)));
        }
        db.eventService.addEvent(newEvent(other, BASE));
        db.eventService.addEvent(newEvent(other, BASE.plusDays(1)));
        assertEquals(ownEvents,
                db.eventService.getEventsByOrganizer(organizer.getUserId()).size());
    }

    // Intervalo [BASE, BASE + 10 h]: fuera, limite inferior, interior, limite superior, fuera
    @ParameterizedTest
    @CsvSource({"-1,0", "0,1", "5,1", "10,1", "11,0"})
    void busquedaPorIntervaloRespetaLosLimites(long offsetHours, int expectedCount) {
        db.eventService.addEvent(newEvent(organizer, BASE.plusHours(offsetHours)));
        assertEquals(expectedCount,
                db.eventService.searchEventsByTimeInterval(BASE, BASE.plusHours(10)).size());
    }

    @Test
    void entradasDisponiblesDeEventoInexistenteEsListaVacia() {
        assertTrue(db.eventService.getAvailableTicketsForEvent(UUID.randomUUID()).isEmpty());
    }

    @Tag("known-bug")
    @Test
    void entradasDisponiblesDeEventoConCategoriaDevuelveLaCategoria() {
        Event event = db.createEvent(organizer, BASE);
        db.createCategory(event, 10);
        assertEquals(1, db.eventService.getAvailableTicketsForEvent(event.getEventId()).size());
    }
}