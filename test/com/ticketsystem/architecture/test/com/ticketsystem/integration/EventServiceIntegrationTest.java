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
import org.junit.jupiter.api.Test;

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

    @Test
    void getAllEventsDevuelveTodosLosEventosAnadidos() {
        db.eventService.addEvent(newEvent(organizer, BASE));
        db.eventService.addEvent(newEvent(organizer, BASE.plusDays(1)));
        assertEquals(2, db.eventService.getAllEvents().size());
    }

    @Test
    void getEventsByOrganizerSoloDevuelveLosDelOrganizador() {
        User other = db.createUser("organizador2");
        db.eventService.addEvent(newEvent(organizer, BASE));
        db.eventService.addEvent(newEvent(other, BASE.plusDays(1)));
        assertEquals(1, db.eventService.getEventsByOrganizer(organizer.getUserId()).size());
    }

    @Test
    void busquedaPorIntervaloDevuelveElEventoInterior() {
        db.eventService.addEvent(newEvent(organizer, BASE.plusHours(5)));
        assertEquals(1, db.eventService.searchEventsByTimeInterval(BASE, BASE.plusHours(10)).size());
    }

    @Test
    void entradasDisponiblesDeEventoInexistenteEsListaVacia() {
        assertTrue(db.eventService.getAvailableTicketsForEvent(UUID.randomUUID()).isEmpty());
    }

    @Test
    void entradasDisponiblesDeEventoConCategoriaDevuelveLaCategoria() {
        Event event = db.createEvent(organizer, BASE);
        db.createCategory(event, 10);
        assertEquals(1, db.eventService.getAvailableTicketsForEvent(event.getEventId()).size());
    }
}