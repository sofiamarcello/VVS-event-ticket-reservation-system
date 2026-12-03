package com.ticketsystem.service;

import com.ticketsystem.model.Event;
import com.ticketsystem.model.TicketCategory;
import com.ticketsystem.repository.EventRepository;
import com.ticketsystem.repository.TicketCategoryRepository;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Service class to handle event-related operations.
 */
public class EventService {
    private final EventRepository eventRepository;
    private final TicketCategoryRepository ticketCategoryRepository;

    public EventService(EventRepository eventRepository, TicketCategoryRepository ticketCategoryRepository) {
        this.eventRepository = eventRepository;
        this.ticketCategoryRepository = ticketCategoryRepository;
    }

    public void addEvent(Event event) {
        eventRepository.save(event);
    }

    public List<Event> searchEventsByTimeInterval(LocalDateTime start, LocalDateTime end) {
        return eventRepository.findEventsByTimeInterval(start, end);
    }

    public Event getEventById(UUID eventId) {
        return eventRepository.findById(eventId).orElse(null);
    }

    public List<Event> getEventsByOrganizer(UUID organizerId) {
        return eventRepository.findEventsByOrganizer(organizerId);
    }

    public List<TicketCategory> getAvailableTicketsForEvent(UUID eventId) {
        Event event = getEventById(eventId);
        if (event == null) {
            return new ArrayList<>();
        }
        return ticketCategoryRepository.findAllByEvent(eventId).stream()
                .filter(category -> category.getAvailableTickets() > 0)
                .toList();
    }

    public void removeEvent(UUID eventId) {
        eventRepository.deleteById(eventId);
    }

    public List<Event> getAllEvents() {
        return eventRepository.findAll();
    }
} 