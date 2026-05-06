package com.campusiq.dto;

import com.campusiq.entity.Event;
import java.util.List;

public class EventInsight {

    private final Event event;
    private final long registeredCount;
    private final int remainingSeats;
    private final int capacityPercent;
    private final boolean registered;
    private final boolean recommended;
    private final String recommendationReason;
    private final int recommendationScore;
    private final boolean trending;
    private final boolean newEvent;
    private final boolean urgent;
    private final String urgencyLabel;
    private final List<String> tags;
    private final int performanceScore;

    public EventInsight(
        Event event,
        long registeredCount,
        int remainingSeats,
        int capacityPercent,
        boolean registered,
        boolean recommended,
        String recommendationReason,
        int recommendationScore,
        boolean trending,
        boolean newEvent,
        boolean urgent,
        String urgencyLabel,
        List<String> tags,
        int performanceScore
    ) {
        this.event = event;
        this.registeredCount = registeredCount;
        this.remainingSeats = remainingSeats;
        this.capacityPercent = capacityPercent;
        this.registered = registered;
        this.recommended = recommended;
        this.recommendationReason = recommendationReason;
        this.recommendationScore = recommendationScore;
        this.trending = trending;
        this.newEvent = newEvent;
        this.urgent = urgent;
        this.urgencyLabel = urgencyLabel;
        this.tags = tags;
        this.performanceScore = performanceScore;
    }

    public Event getEvent() {
        return event;
    }

    public long getRegisteredCount() {
        return registeredCount;
    }

    public int getRemainingSeats() {
        return remainingSeats;
    }

    public int getCapacityPercent() {
        return capacityPercent;
    }

    public boolean isRegistered() {
        return registered;
    }

    public boolean isRecommended() {
        return recommended;
    }

    public String getRecommendationReason() {
        return recommendationReason;
    }

    public int getRecommendationScore() {
        return recommendationScore;
    }

    public boolean isTrending() {
        return trending;
    }

    public boolean isNewEvent() {
        return newEvent;
    }

    public boolean isUrgent() {
        return urgent;
    }

    public String getUrgencyLabel() {
        return urgencyLabel;
    }

    public List<String> getTags() {
        return tags;
    }

    public int getPerformanceScore() {
        return performanceScore;
    }

    public boolean isFull() {
        return remainingSeats <= 0;
    }
}
