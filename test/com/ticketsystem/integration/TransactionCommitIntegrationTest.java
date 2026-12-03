package com.ticketsystem.integration;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.ticketsystem.model.Event;
import com.ticketsystem.model.EventType;
import com.ticketsystem.model.Reservation;
import com.ticketsystem.model.TicketCategory;
import com.ticketsystem.model.User;

import java.sql.SQLException;
import java.time.LocalDateTime;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Integracion funcional (caja negra): los cambios de los repositorios quedan confirmados
 * (commit) en la base de datos. Se comprueba leyendo desde una segunda conexion, que solo
 * ve lo confirmado. Un solo assert por prueba.
 */
class TransactionCommitIntegrationTest {

    private static final LocalDateTime DATE = LocalDateTime.of(2027, 6, 10, 20, 0);

    private static final String COUNT_EVENT = "SELECT COUNT(*) FROM events WHERE event_id = ?";
    private static final String COUNT_EVENT_NAME =
            "SELECT COUNT(*) FROM events WHERE event_id = ? AND name = ?";
    private static final String COUNT_RESERVATION =
            "SELECT COUNT(*) FROM reservations WHERE reservation_id = ?";

    private DatabaseFixture db;
    private User organizer;

    @BeforeEach
    void setUp() throws SQLException {
        db = new DatabaseFixture();
        organizer = db.createUser("organizador");
    }

    @AfterEach
    void tearDown() throws SQLException {
        db.close();
    }

    private Reservation saveReservation() throws SQLException {
        Event event = db.createEvent(organizer, DATE);
        TicketCategory category = db.createCategory(event, 10);
        db.commit();
        Reservation reservation = new Reservation(event, category, 2, organizer.getUserId());
        db.reservationRepository.save(reservation);
        return reservation;
    }

    @Test
    void eventoGuardadoQuedaConfirmadoEnLaBaseDeDatos() throws SQLException {
        Event event = new Event("Concierto", DATE, "Madrid", EventType.CONCERT, organizer);
        db.eventRepository.save(event);
        assertEquals(1, db.countSeenByAnotherConnection(COUNT_EVENT, event.getEventId()));
    }

    @Test
    void eventoActualizadoQuedaConfirmadoEnLaBaseDeDatos() throws SQLException {
        Event event = db.createEvent(organizer, DATE);
        db.commit();
        db.eventRepository.update(event.getEventId(),
                new Event(event.getEventId(), "Otro", DATE, "Madrid", EventType.CONCERT, organizer));
        assertEquals(1,
                db.countSeenByAnotherConnection(COUNT_EVENT_NAME, event.getEventId(), "Otro"));
    }

    @Test
    void eventoEliminadoQuedaConfirmadoEnLaBaseDeDatos() throws SQLException {
        Event event = db.createEvent(organizer, DATE);
        db.commit();
        db.eventRepository.deleteById(event.getEventId());
        assertEquals(0, db.countSeenByAnotherConnection(COUNT_EVENT, event.getEventId()));
    }

    @Test
    void reservaGuardadaQuedaConfirmadaEnLaBaseDeDatos() throws SQLException {
        Reservation reservation = saveReservation();
        assertEquals(1,
                db.countSeenByAnotherConnection(COUNT_RESERVATION, reservation.getReservationId()));
    }

    @Test
    void reservaEliminadaQuedaConfirmadaEnLaBaseDeDatos() throws SQLException {
        Reservation reservation = saveReservation();
        db.reservationRepository.deleteById(reservation.getReservationId());
        assertEquals(0,
                db.countSeenByAnotherConnection(COUNT_RESERVATION, reservation.getReservationId()));
    }
}