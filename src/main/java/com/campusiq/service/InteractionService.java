package com.campusiq.service;

import com.campusiq.entity.Event;
import com.campusiq.entity.InteractionLog;
import com.campusiq.entity.InteractionType;
import com.campusiq.entity.User;
import com.campusiq.repository.EventRepository;
import com.campusiq.repository.InteractionLogRepository;
import com.campusiq.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class InteractionService {

    private final InteractionLogRepository interactionLogRepository;
    private final UserRepository userRepository;
    private final EventRepository eventRepository;
    private final CurrentUserService currentUserService;

    public InteractionService(
        InteractionLogRepository interactionLogRepository,
        UserRepository userRepository,
        EventRepository eventRepository,
        CurrentUserService currentUserService
    ) {
        this.interactionLogRepository = interactionLogRepository;
        this.userRepository = userRepository;
        this.eventRepository = eventRepository;
        this.currentUserService = currentUserService;
    }

    @Transactional
    public void recordCurrentUser(Long eventId, InteractionType type) {
        User user = currentUserService.requireCurrentUser();
        record(user.getId(), eventId, type);
    }

    @Transactional
    public void record(Long userId, Long eventId, InteractionType type) {
        if (userId == null || eventId == null || type == null) {
            return;
        }

        User userReference = userRepository.getReferenceById(userId);
        Event eventReference = eventRepository.getReferenceById(eventId);

        InteractionLog interactionLog = new InteractionLog();
        interactionLog.setUser(userReference);
        interactionLog.setEvent(eventReference);
        interactionLog.setType(type);
        interactionLogRepository.save(interactionLog);
    }
}
