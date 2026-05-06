package com.campusiq.service;

import com.campusiq.dto.EventInsight;
import com.campusiq.dto.EventRecommendation;
import com.campusiq.entity.Event;
import com.campusiq.entity.InteractionType;
import com.campusiq.entity.User;
import com.campusiq.repository.InteractionLogRepository;
import com.campusiq.repository.RegistrationRepository;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class EventIntelligenceService {

    private final RegistrationRepository registrationRepository;
    private final InteractionLogRepository interactionLogRepository;
    private final KeywordService keywordService;

    public EventIntelligenceService(
        RegistrationRepository registrationRepository,
        InteractionLogRepository interactionLogRepository,
        KeywordService keywordService
    ) {
        this.registrationRepository = registrationRepository;
        this.interactionLogRepository = interactionLogRepository;
        this.keywordService = keywordService;
    }

    @Transactional(readOnly = true)
    public List<EventInsight> enrich(List<Event> events, User user, List<EventRecommendation> recommendations) {
        Map<Long, EventRecommendation> recommendationByEventId = recommendations == null
            ? Map.of()
            : recommendations.stream()
                .collect(Collectors.toMap(recommendation -> recommendation.getEvent().getId(), Function.identity(), (a, b) -> a));
        return enrich(events, user, recommendationByEventId);
    }

    @Transactional(readOnly = true)
    public EventInsight enrich(Event event, User user, EventRecommendation recommendation) {
        Map<Long, EventRecommendation> recommendationByEventId = recommendation == null
            ? Map.of()
            : Map.of(event.getId(), recommendation);
        return enrich(List.of(event), user, recommendationByEventId).get(0);
    }

    public List<EventInsight> topPopular(List<EventInsight> insights, int limit) {
        if (insights == null || limit <= 0) {
            return List.of();
        }
        return insights.stream()
            .sorted(
                Comparator.comparingLong(EventInsight::getRegisteredCount).reversed()
                    .thenComparing(EventInsight::getPerformanceScore, Comparator.reverseOrder())
                    .thenComparing(insight -> insight.getEvent().getEventDate(), Comparator.nullsLast(Comparator.naturalOrder()))
            )
            .limit(limit)
            .toList();
    }

    public List<EventInsight> topTrending(List<EventInsight> insights, int limit) {
        if (insights == null || limit <= 0) {
            return List.of();
        }
        return insights.stream()
            .filter(insight -> insight.getRegisteredCount() > 0 || insight.isTrending())
            .sorted(
                Comparator.comparing(EventInsight::isTrending).reversed()
                    .thenComparing(EventInsight::getRegisteredCount, Comparator.reverseOrder())
                    .thenComparing(EventInsight::getPerformanceScore, Comparator.reverseOrder())
                    .thenComparing(insight -> insight.getEvent().getEventDate(), Comparator.nullsLast(Comparator.naturalOrder()))
            )
            .limit(limit)
            .toList();
    }

    private List<EventInsight> enrich(
        List<Event> events,
        User user,
        Map<Long, EventRecommendation> recommendationByEventId
    ) {
        if (events == null || events.isEmpty()) {
            return List.of();
        }

        Map<Long, Long> countsByEvent = toLongMap(registrationRepository.countRegistrationsByEvent());
        Map<Long, Long> recentRegistrationsByEvent = toLongMap(
            registrationRepository.countRecentRegistrationsByEvent(LocalDateTime.now().minusDays(7))
        );
        Map<Long, Long> recentInteractionsByEvent = toLongMap(
            interactionLogRepository.countRecentInteractionsByEvent(LocalDateTime.now().minusDays(7))
        );
        Map<Long, Long> viewsByEvent = toLongMap(interactionLogRepository.countByTypeGrouped(InteractionType.VIEW));
        Set<Long> registeredEventIds = user != null && user.getId() != null
            ? new HashSet<>(registrationRepository.findEventIdsByUserId(user.getId()))
            : Set.of();

        long strongestRecentSignal = recentRegistrationsByEvent.values().stream()
            .mapToLong(Long::longValue)
            .max()
            .orElse(0);
        LocalDate today = LocalDate.now();

        return events.stream()
            .map(event -> {
                long registeredCount = countsByEvent.getOrDefault(event.getId(), 0L);
                int maxParticipants = Math.max(1, event.getMaxParticipants());
                int remainingSeats = Math.max(0, event.getMaxParticipants() - (int) registeredCount);
                int capacityPercent = Math.min(100, (int) Math.round((registeredCount * 100.0) / maxParticipants));
                long recentRegistrations = recentRegistrationsByEvent.getOrDefault(event.getId(), 0L);
                long recentInteractions = recentInteractionsByEvent.getOrDefault(event.getId(), 0L);
                long viewCount = viewsByEvent.getOrDefault(event.getId(), 0L);
                int performanceScore = performanceScore(capacityPercent, recentRegistrations, recentInteractions, viewCount);
                boolean trending = recentRegistrations > 0
                    && (recentRegistrations == strongestRecentSignal || performanceScore >= 55 || capacityPercent >= 65);
                boolean newEvent = event.getEventDate() != null
                    && !event.getEventDate().isBefore(today)
                    && !event.getEventDate().isAfter(today.plusDays(14));
                String urgencyLabel = urgencyLabel(event, remainingSeats, capacityPercent, today);
                EventRecommendation recommendation = recommendationByEventId.get(event.getId());

                return new EventInsight(
                    event,
                    registeredCount,
                    remainingSeats,
                    capacityPercent,
                    registeredEventIds.contains(event.getId()),
                    recommendation != null,
                    recommendation == null ? "" : recommendation.getReason(),
                    recommendation == null ? 0 : recommendation.getScore(),
                    trending,
                    newEvent,
                    !urgencyLabel.isBlank(),
                    urgencyLabel,
                    List.copyOf(keywordService.displayTags(event)),
                    performanceScore
                );
            })
            .toList();
    }

    private int performanceScore(long capacityPercent, long recentRegistrations, long recentInteractions, long views) {
        double weightedScore = (capacityPercent * 0.55)
            + Math.min(30, recentRegistrations * 12)
            + Math.min(15, recentInteractions * 3)
            + Math.min(10, views);
        return Math.min(100, (int) Math.round(weightedScore));
    }

    private String urgencyLabel(Event event, int remainingSeats, int capacityPercent, LocalDate today) {
        if (remainingSeats <= 0) {
            return "Event full";
        }
        if (remainingSeats <= 3) {
            return "Only " + remainingSeats + " seats left";
        }
        if (capacityPercent >= 75) {
            return "Filling fast";
        }
        if (event.getEventDate() != null
            && !event.getEventDate().isBefore(today)
            && !event.getEventDate().isAfter(today.plusDays(2))) {
            return "Registration closes soon";
        }
        return "";
    }

    private Map<Long, Long> toLongMap(List<Object[]> rows) {
        Map<Long, Long> values = new HashMap<>();
        for (Object[] row : rows) {
            values.put((Long) row[0], (Long) row[1]);
        }
        return values;
    }
}
