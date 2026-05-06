package com.campusiq.service;

import com.campusiq.entity.Event;
import com.campusiq.entity.Registration;
import com.campusiq.entity.User;
import com.campusiq.entity.InteractionType;
import com.campusiq.repository.EventRepository;
import com.campusiq.repository.RegistrationRepository;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class RegistrationService {

    private final RegistrationRepository registrationRepository;
    private final EventRepository eventRepository;
    private final CurrentUserService currentUserService;
    private final InteractionService interactionService;

    public RegistrationService(
        RegistrationRepository registrationRepository,
        EventRepository eventRepository,
        CurrentUserService currentUserService,
        InteractionService interactionService
    ) {
        this.registrationRepository = registrationRepository;
        this.eventRepository = eventRepository;
        this.currentUserService = currentUserService;
        this.interactionService = interactionService;
    }

    @Transactional
    public Registration registerCurrentUser(Long eventId) {
        User user = currentUserService.requireCurrentUser();
        Event event = eventRepository.findLockedById(eventId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Event not found"));

        if (registrationRepository.existsByUserIdAndEventId(user.getId(), event.getId())) {
            throw new IllegalStateException("You are already registered for this event.");
        }

        long registeredCount = registrationRepository.countByEventId(event.getId());
        if (registeredCount >= event.getMaxParticipants()) {
            throw new IllegalStateException("This event has reached its participant limit.");
        }

        Registration registration = new Registration();
        registration.setUser(user);
        registration.setEvent(event);
        Registration savedRegistration = registrationRepository.save(registration);
        interactionService.record(user.getId(), event.getId(), InteractionType.REGISTER);
        return savedRegistration;
    }

    @Transactional
    public void unregisterCurrentUser(Long eventId) {
        User user = currentUserService.requireCurrentUser();
        Registration registration = registrationRepository.findByUserIdAndEventId(user.getId(), eventId)
            .orElseThrow(() -> new IllegalStateException("You are not registered for this event."));
        Long resolvedEventId = registration.getEvent().getId();
        registrationRepository.delete(registration);
        interactionService.record(user.getId(), resolvedEventId, InteractionType.UNREGISTER);
    }

    @Transactional(readOnly = true)
    public boolean isRegistered(User user, Event event) {
        return user != null
            && user.getId() != null
            && event != null
            && event.getId() != null
            && registrationRepository.existsByUserIdAndEventId(user.getId(), event.getId());
    }

    @Transactional(readOnly = true)
    public long countForEvent(Event event) {
        return event == null || event.getId() == null ? 0 : registrationRepository.countByEventId(event.getId());
    }

    @Transactional(readOnly = true)
    public long countForUser(User user) {
        return user == null || user.getId() == null ? 0 : registrationRepository.countByUserId(user.getId());
    }

    @Transactional(readOnly = true)
    public long countRegistrations() {
        return registrationRepository.count();
    }

    @Transactional(readOnly = true)
    public List<Registration> findForUser(User user) {
        if (user == null || user.getId() == null) {
            return List.of();
        }
        return registrationRepository.findByUserIdOrderByRegisteredAtDesc(user.getId());
    }

    @Transactional(readOnly = true)
    public List<Registration> findAllRegistrations() {
        return registrationRepository.findAllByOrderByRegisteredAtDesc();
    }

    @Transactional(readOnly = true)
    public List<Registration> findRawForUser(User user) {
        if (user == null || user.getId() == null) {
            return List.of();
        }
        return registrationRepository.findByUserId(user.getId());
    }

    @Transactional(readOnly = true)
    public List<Registration> findForEvent(Long eventId) {
        if (eventId == null) {
            return List.of();
        }
        return registrationRepository.findByEventIdOrderByRegisteredAtDesc(eventId);
    }
}
