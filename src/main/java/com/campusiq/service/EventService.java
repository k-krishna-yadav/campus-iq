package com.campusiq.service;

import com.campusiq.dto.EventRequest;
import com.campusiq.entity.Event;
import com.campusiq.entity.User;
import com.campusiq.repository.EventRepository;
import com.campusiq.repository.InteractionLogRepository;
import com.campusiq.repository.RegistrationRepository;
import java.time.LocalDate;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class EventService {

    private final EventRepository eventRepository;
    private final RegistrationRepository registrationRepository;
    private final InteractionLogRepository interactionLogRepository;

    public EventService(
        EventRepository eventRepository,
        RegistrationRepository registrationRepository,
        InteractionLogRepository interactionLogRepository
    ) {
        this.eventRepository = eventRepository;
        this.registrationRepository = registrationRepository;
        this.interactionLogRepository = interactionLogRepository;
    }

    @Transactional(readOnly = true)
    public List<Event> findAllEvents() {
        return eventRepository.findAllByOrderByEventDateAscEventTimeAsc();
    }

    @Transactional(readOnly = true)
    public List<Event> searchEvents(String query) {
        if (query == null || query.trim().isEmpty()) {
            return findAllEvents();
        }
        String trimmedQuery = query.trim();
        return eventRepository
            .findByTitleContainingIgnoreCaseOrDepartmentContainingIgnoreCaseOrderByEventDateAscEventTimeAsc(
                trimmedQuery,
                trimmedQuery
            );
    }

    @Transactional(readOnly = true)
    public Event getEvent(Long id) {
        return eventRepository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Event not found"));
    }

    @Transactional
    public Event createEvent(EventRequest request) {
        return createEvent(request, null);
    }

    @Transactional
    public Event createEvent(EventRequest request, User creator) {
        Event event = new Event();
        copyToEntity(request, event);
        event.setCreatedBy(creator);
        return eventRepository.save(event);
    }

    @Transactional
    public Event updateEvent(Long id, EventRequest request) {
        Event event = getEvent(id);
        copyToEntity(request, event);
        return eventRepository.save(event);
    }

    @Transactional
    public Event updateEventOwnedBy(Long id, EventRequest request, User actor) {
        Event event = getEvent(id);
        requireOwnership(event, actor);
        copyToEntity(request, event);
        return eventRepository.save(event);
    }

    @Transactional
    public void deleteEvent(Long id) {
        Event event = getEvent(id);
        registrationRepository.deleteByEventId(event.getId());
        interactionLogRepository.deleteByEventId(event.getId());
        eventRepository.delete(event);
    }

    @Transactional
    public void deleteEventOwnedBy(Long id, User actor) {
        Event event = getEvent(id);
        requireOwnership(event, actor);
        registrationRepository.deleteByEventId(event.getId());
        interactionLogRepository.deleteByEventId(event.getId());
        eventRepository.delete(event);
    }

    @Transactional(readOnly = true)
    public boolean canManageEvent(Event event, User actor) {
        if (event == null) {
            return false;
        }
        if (event.getCreatedBy() == null) {
            return true;
        }
        if (actor == null || actor.getId() == null) {
            return false;
        }
        return actor.getId().equals(event.getCreatedBy().getId());
    }

    public EventRequest toRequest(Event event) {
        EventRequest request = new EventRequest();
        request.setId(event.getId());
        request.setTitle(event.getTitle());
        request.setDescription(event.getDescription());
        request.setEventDate(event.getEventDate());
        request.setEventTime(event.getEventTime());
        request.setVenue(event.getVenue());
        request.setDepartment(event.getDepartment());
        request.setMaxParticipants(event.getMaxParticipants());
        request.setImageUrl(event.getImageUrl());
        return request;
    }

    @Transactional(readOnly = true)
    public long countEvents() {
        return eventRepository.count();
    }

    @Transactional(readOnly = true)
    public long countUpcomingEvents() {
        return eventRepository.countByEventDateGreaterThanEqual(LocalDate.now());
    }

    @Transactional(readOnly = true)
    public long countPastEvents() {
        return eventRepository.countByEventDateBefore(LocalDate.now());
    }

    private void copyToEntity(EventRequest request, Event event) {
        event.setTitle(request.getTitle().trim());
        event.setDescription(request.getDescription().trim());
        event.setEventDate(request.getEventDate());
        event.setEventTime(request.getEventTime());
        event.setVenue(request.getVenue().trim());
        event.setDepartment(request.getDepartment().trim());
        event.setMaxParticipants(request.getMaxParticipants());
        event.setImageUrl(request.getImageUrl().trim());
    }

    private void requireOwnership(Event event, User actor) {
        if (!canManageEvent(event, actor)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You can only manage events you created.");
        }
    }
}
