package com.campusiq.service;

import com.campusiq.dto.EventRecommendation;
import com.campusiq.entity.Event;
import com.campusiq.entity.InteractionType;
import com.campusiq.entity.Registration;
import com.campusiq.entity.User;
import com.campusiq.repository.EventRepository;
import com.campusiq.repository.InteractionLogRepository;
import com.campusiq.repository.RegistrationRepository;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RecommendationService {

    private final EventRepository eventRepository;
    private final RegistrationService registrationService;
    private final RegistrationRepository registrationRepository;
    private final InteractionLogRepository interactionLogRepository;
    private final KeywordService keywordService;

    public RecommendationService(
        EventRepository eventRepository,
        RegistrationService registrationService,
        RegistrationRepository registrationRepository,
        InteractionLogRepository interactionLogRepository,
        KeywordService keywordService
    ) {
        this.eventRepository = eventRepository;
        this.registrationService = registrationService;
        this.registrationRepository = registrationRepository;
        this.interactionLogRepository = interactionLogRepository;
        this.keywordService = keywordService;
    }

    @Transactional(readOnly = true)
    public List<EventRecommendation> recommendFor(User user, int limit) {
        if (user == null || limit <= 0) {
            return List.of();
        }

        List<Registration> registrations = registrationService.findRawForUser(user);
        Set<Long> registeredEventIds = registrations.stream()
            .map(Registration::getEvent)
            .map(Event::getId)
            .collect(Collectors.toSet());
        Set<String> pastDepartments = registrations.stream()
            .map(Registration::getEvent)
            .map(Event::getDepartment)
            .map(keywordService::normalize)
            .filter(value -> !value.isBlank())
            .collect(Collectors.toSet());
        Set<String> pastTitleKeywords = registrations.stream()
            .map(Registration::getEvent)
            .flatMap(event -> keywordService.keywords(event).stream())
            .collect(Collectors.toSet());
        Map<Long, Long> userEngagementByEvent = toLongMap(interactionLogRepository.countByUserGrouped(user.getId()));
        Map<Long, Long> userViewsByEvent = toLongMap(
            interactionLogRepository.countByUserAndTypeGrouped(user.getId(), InteractionType.VIEW)
        );
        Map<Long, Long> registrationCountsByEvent = toLongMap(registrationRepository.countRegistrationsByEvent());

        LocalDate today = LocalDate.now();
        List<EventRecommendation> recommendations = new ArrayList<>();
        for (Event event : eventRepository.findAllByOrderByEventDateAscEventTimeAsc()) {
            if (registeredEventIds.contains(event.getId())) {
                continue;
            }

            int score = 0;
            Set<String> reasons = new LinkedHashSet<>();
            String eventDepartment = keywordService.normalize(event.getDepartment());
            String studentDepartment = keywordService.normalize(user.getDepartment());

            if (!studentDepartment.isBlank() && studentDepartment.equals(eventDepartment)) {
                score += 50;
                reasons.add("Matches your department");
            }

            if (!eventDepartment.isBlank() && pastDepartments.contains(eventDepartment)) {
                score += 30;
                reasons.add("Similar to events you joined");
            }

            Set<String> candidateKeywords = keywordService.keywords(event);
            Set<String> overlap = new HashSet<>(candidateKeywords);
            overlap.retainAll(pastTitleKeywords);
            if (!overlap.isEmpty()) {
                score += Math.min(20, overlap.size() * 5);
                reasons.add("Aligned with your interests");
            }

            long engagement = userEngagementByEvent.getOrDefault(event.getId(), 0L);
            if (engagement > 0) {
                score += Math.min(18, (int) engagement * 6);
                reasons.add("You explored this event");
            }

            long views = userViewsByEvent.getOrDefault(event.getId(), 0L);
            if (views > 1) {
                score += 8;
                reasons.add("Worth a second look");
            }

            long eventRegistrationCount = registrationCountsByEvent.getOrDefault(event.getId(), 0L);
            if (eventRegistrationCount >= Math.max(3, event.getMaxParticipants() / 3)) {
                score += 10;
                reasons.add("Popular on campus");
            }

            if (event.getEventDate() != null && !event.getEventDate().isBefore(today)) {
                score += 5;
            }

            if (score > 0 && !reasons.isEmpty()) {
                recommendations.add(new EventRecommendation(event, String.join(" + ", reasons), score));
            }
        }

        return recommendations.stream()
            .sorted(
                Comparator.comparingInt(EventRecommendation::getScore).reversed()
                    .thenComparing(recommendation -> recommendation.getEvent().getEventDate(), Comparator.nullsLast(Comparator.naturalOrder()))
                    .thenComparing(recommendation -> recommendation.getEvent().getEventTime(), Comparator.nullsLast(Comparator.naturalOrder()))
            )
            .limit(limit)
            .toList();
    }

    private Map<Long, Long> toLongMap(List<Object[]> rows) {
        Map<Long, Long> values = new HashMap<>();
        for (Object[] row : rows) {
            values.put((Long) row[0], (Long) row[1]);
        }
        return values;
    }
}
