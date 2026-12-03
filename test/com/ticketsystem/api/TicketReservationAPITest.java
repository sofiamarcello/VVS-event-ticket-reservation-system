package com.ticketsystem.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Scanner;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.ticketsystem.api.TicketReservationAPI;
import com.ticketsystem.model.Event;
import com.ticketsystem.model.EventType;
import com.ticketsystem.model.TicketCategory;
import com.ticketsystem.model.User;
import com.ticketsystem.repository.EventRepository;
import com.ticketsystem.repository.ReservationRepository;
import com.ticketsystem.repository.TicketCategoryRepository;
import com.ticketsystem.repository.UserRepository;
import com.ticketsystem.support.DatabaseTestSupport;

class TicketReservationAPITest {
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private Connection connection;
    private UserRepository userRepository;
    private EventRepository eventRepository;
    private TicketCategoryRepository categoryRepository;
    private ReservationRepository reservationRepository;

    @BeforeEach
    void setUp() throws Exception {
        connection = DatabaseTestSupport.openConnection();
        userRepository = new UserRepository(connection);
        eventRepository = new EventRepository(connection, userRepository);
        categoryRepository = new TicketCategoryRepository(connection);
        reservationRepository = new ReservationRepository(connection, userRepository);
    }

    @AfterEach
    void tearDown() throws Exception {
        connection.close();
    }

    @Test
    void userCanSearchEventsReserveTicketsAndViewReservations() throws Exception {
        User organizer = new User("organizer", "organizer-password", "FIRM");
        User customer = new User("customer", "customer-password", "USER");
        userRepository.save(organizer);
        userRepository.save(customer);
        Event event = new Event("System Event", LocalDateTime.now().plusDays(1), "Coruña",
                EventType.CONCERT, organizer);
        eventRepository.save(event);
        categoryRepository.save(new TicketCategory("Standard", event, 20.0, 10));

        LocalDateTime start = LocalDateTime.now().minusDays(1);
        LocalDateTime end = LocalDateTime.now().plusDays(2);
        String input = String.join("\n",
                "1", start.format(DATE_FORMAT), end.format(DATE_FORMAT),
                "2", "1", "1", "2",
                "3", "customer", "customer-password",
                "2", "1", "1", "1",
                "3", "4", "0", "");
        String output = run(input);

        assertTrue(output.contains("Event: System Event"));
        assertTrue(output.contains("Reservation successful!"));
        assertTrue(output.contains("Login successful!"));
        assertTrue(output.contains("Status: CONFIRMED"));
        assertTrue(output.contains("Logged out successfully."));
        assertEquals(1, reservationRepository.findAllByUser(customer.getUserId()).size());
        assertEquals(7, categoryRepository.findAllByEvent(event.getEventId()).getFirst().getAvailableTickets());
    }

    @Test
    void firmCanCreateAnEventAndAddATicketCategory() throws Exception {
        User firm = new User("firm", "firm-password", "FIRM");
        userRepository.save(firm);
        String validDate = LocalDateTime.now().plusDays(3).format(DATE_FORMAT);
        String input = String.join("\n",
                "3", "firm", "firm-password",
                "99",
                "2",
                "1", "Event with invalid date", "Coruña", "not-a-date",
                "1", "Event with invalid type", "Coruña", validDate, "UNKNOWN",
                "1", "Concert", "Coruña", validDate, "CONCERT",
                "2", "0",
                "2", "1", "VIP", "50", "25",
                "3",
                "3", "firm", "firm-password",
                "0", "");
        String output = run(input);

        assertTrue(output.contains("No Events Found!"));
        assertTrue(output.contains("Invalid date format."));
        assertTrue(output.contains("Invalid event type."));
        assertTrue(output.contains("Event created successfully!"));
        assertTrue(output.contains("Invalid choice"));
        assertTrue(output.contains("Ticket category for given event created successfully."));
        assertEquals(1, eventRepository.findEventsByOrganizer(firm.getUserId()).size());
        assertEquals(1, categoryRepository.findAll().size());
    }

    @Test
    void viewingReservationsWithoutALoggedInUserPromptsForLogin() throws Exception {
        TicketReservationAPI api = new TicketReservationAPI(userRepository, eventRepository,
                categoryRepository, reservationRepository, new Scanner(""));
        Method viewReservations = TicketReservationAPI.class.getDeclaredMethod("viewUserReservations");
        viewReservations.setAccessible(true);
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        PrintStream originalOut = System.out;
        try (PrintStream capturedOut = new PrintStream(output, true, StandardCharsets.UTF_8)) {
            System.setOut(capturedOut);
            viewReservations.invoke(api);
        } finally {
            System.setOut(originalOut);
        }

        assertTrue(output.toString(StandardCharsets.UTF_8).contains("Please login first."));
    }

    @Test
    void reservationFlowRejectsInvalidSelectionsAndUnavailableQuantities() throws Exception {
        User organizer = new User("organizer", "organizer-password", "FIRM");
        userRepository.save(organizer);
        Event event = new Event("Limited Event", LocalDateTime.now().plusDays(1), "Coruña",
                EventType.CONCERT, organizer);
        eventRepository.save(event);
        categoryRepository.save(new TicketCategory("Last Ticket", event, 20.0, 1));

        String input = String.join("\n",
                "2", "0",
                "2", "1", "0",
                "2", "1", "1", "2",
                "0", "");
        String output = run(input);

        assertTrue(output.contains("Invalid event selection."));
        assertTrue(output.contains("Invalid category selection."));
        assertTrue(output.contains("Not enough tickets available"));
        assertEquals(0, reservationRepository.findAll().size());
        assertEquals(1, categoryRepository.findAllByEvent(event.getEventId()).getFirst().getAvailableTickets());
    }

    @Test
    void guestReceivesMessagesForInvalidInputsAndEmptySearchResults() throws Exception {
        LocalDateTime start = LocalDateTime.now().minusDays(1);
        LocalDateTime end = LocalDateTime.now().plusDays(1);
        String input = String.join("\n",
                "9",
                "1", "invalid-date",
                "1", start.format(DATE_FORMAT), "invalid-date",
                "1", start.format(DATE_FORMAT), end.format(DATE_FORMAT),
                "2",
                "3", "missing", "password",
                "4", "new-user", "password", "user",
                "5", "99", "3", "4",
                "4", "new-user", "password", "user",
                "0", "");
        String output = run(input);

        assertTrue(output.contains("Invalid choice. Please try again."));
        assertTrue(output.contains("Invalid date format. Please try again."));
        assertTrue(output.contains("No events available."));
        assertTrue(output.contains("No events available for reservation."));
        assertTrue(output.contains("Invalid username or password."));
        assertTrue(output.contains("Registration successful!"));
        assertTrue(output.contains("No reservations found."));
        assertTrue(output.contains("Username already exists"));
        assertEquals(1, userRepository.findAll().size());
    }

    private String run(String input) {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        PrintStream originalOut = System.out;
        try (Scanner scanner = new Scanner(input);
             PrintStream capturedOut = new PrintStream(output, true, StandardCharsets.UTF_8)) {
            System.setOut(capturedOut);
            new TicketReservationAPI(userRepository, eventRepository, categoryRepository,
                    reservationRepository, scanner).run();
        } finally {
            System.setOut(originalOut);
        }
        return output.toString(StandardCharsets.UTF_8);
    }
}
