package com.campusiq.dto;

import com.campusiq.entity.Event;

public class EventRecommendation {

    private final Event event;
    private final String reason;
    private final int score;

    public EventRecommendation(Event event, String reason, int score) {
        this.event = event;
        this.reason = reason;
        this.score = score;
    }

    public Event getEvent() {
        return event;
    }

    public String getReason() {
        return reason;
    }

    public int getScore() {
        return score;
    }
}
