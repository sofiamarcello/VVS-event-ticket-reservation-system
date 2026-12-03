package com.ticketsystem.integration;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;

import com.ticketsystem.model.Event;
import com.ticketsystem.model.EventType;
import com.ticketsystem.model.TicketCategory;
import com.ticketsystem.model.User;

import java.sql.SQLException;
import java.time.LocalDateTime;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

/**
 * Integracion funcional (caja negra): Event, User y TicketCategory persistidos y
 * recuperados a traves de sus repositorios reales sobre H2. Un solo assert por prueba.
 */
class EventPersistenceIntegrationTest {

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

    @Test
    void eventoGuardadoSePuedeRecuperarPorId() {
        Event saved = db.createEvent(organizer, BASE);
        String name = db.eventRepository.findById(saved.getEventId()).orElseThrow().getName();
        assertEquals(saved.getName(), name);
    }

    // Una prueba por cada valor del enumerado EventType (CONCERT, SPORTS, THEATRE)
    @ParameterizedTest
    @EnumSource(EventType.class)
    void tipoDeEventoSeConservaAlGuardarYRecuperar(EventType type) {
        Event saved = db.createEvent(organizer, BASE, type);
        EventType loaded = db.eventRepository.findById(saved.getEventId()).orElseThrow().getType();
        assertEquals(type, loaded);
    }

    @Test
    void eventoRecuperadoConservaSuOrganizador() {
        Event saved = db.createEvent(organizer, BASE);
        Event loaded = db.eventRepository.findById(saved.getEventId()).orElseThrow();
        assertEquals(organizer.getUserId(), loaded.getOrganizer().getUserId());
    }

    @Test
    void findAllDevuelveTodosLosEventosGuardados() {
        db.createEvent(organizer, BASE);
        db.createEvent(organizer, BASE.plusDays(1));
        assertEquals(2, db.eventRepository.findAll().size());
    }

    @Tag("known-bug")
    @Test
    void findAllNoFallaSiElOrganizadorFueEliminado() {
        db.createEvent(organizer, BASE);
        db.userRepository.deleteById(organizer.getUserId());
        assertDoesNotThrow(() -> db.eventRepository.findAll());
    }

    // Intervalo [BASE, BASE + 10 h]: fuera por debajo, limite inferior, interior,
    // limite superior y fuera por encima (analisis de valores limite)
    @ParameterizedTest
    @CsvSource({"-1,0", "0,1", "5,1", "10,1", "11,0"})
    void busquedaPorIntervaloRespetaLosLimites(long offsetHours, int expectedCount) {
        db.createEvent(organizer, BASE.plusHours(offsetHours));
        int found = db.eventRepository
                .findEventsByTimeInterval(BASE, BASE.plusHours(10)).size();
        assertEquals(expectedCount, found);
    }

    @Tag("known-bug")
    @Test
    void eventoRecuperadoDeLaBaseDeDatosPermiteAnadirCategorias() {
        Event saved = db.createEvent(organizer, BASE);
        TicketCategory category = db.createCategory(saved, 10);
        Event loaded = db.eventRepository.findById(saved.getEventId()).orElseThrow();
        assertDoesNotThrow(() -> loaded.addTicketCategory(category));
    }

    @Test
    void eventosPorOrganizadorSoloDevuelveLosDelOrganizador() {
        User other = db.createUser("organizador2");
        db.createEvent(organizer, BASE);
        db.createEvent(other, BASE.plusDays(1));
        assertEquals(1, db.eventRepository.findEventsByOrganizer(organizer.getUserId()).size());
    }

    @Test
    void categoriasPorEventoSoloDevuelveLasDelEvento() {
        Event eventA = db.createEvent(organizer, BASE);
        Event eventB = db.createEvent(organizer, BASE.plusDays(1));
        db.createCategory(eventA, 10);
        db.createCategory(eventA, 20);
        db.createCategory(eventB, 30);
        assertEquals(2, db.ticketCategoryRepository.findAllByEvent(eventA.getEventId()).size());
    }
}