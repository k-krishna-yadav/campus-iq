package com.campusiq.dto;

import java.util.List;

public class AiEventInsight {

    private final boolean available;
    private final String summary;
    private final String audience;
    private final List<String> skills;
    private final String careerValue;
    private final String suggestedPrep;
    private final String statusMessage;

    private AiEventInsight(
        boolean available,
        String summary,
        String audience,
        List<String> skills,
        String careerValue,
        String suggestedPrep,
        String statusMessage
    ) {
        this.available = available;
        this.summary = summary;
        this.audience = audience;
        this.skills = skills == null ? List.of() : List.copyOf(skills);
        this.careerValue = careerValue;
        this.suggestedPrep = suggestedPrep;
        this.statusMessage = statusMessage;
    }

    public static AiEventInsight available(
        String summary,
        String audience,
        List<String> skills,
        String careerValue,
        String suggestedPrep
    ) {
        return new AiEventInsight(true, summary, audience, skills, careerValue, suggestedPrep, "");
    }

    public static AiEventInsight unavailable(String statusMessage) {
        return new AiEventInsight(false, "", "", List.of(), "", "", statusMessage);
    }

    public boolean isAvailable() {
        return available;
    }

    public String getSummary() {
        return summary;
    }

    public String getAudience() {
        return audience;
    }

    public List<String> getSkills() {
        return skills;
    }

    public String getCareerValue() {
        return careerValue;
    }

    public String getSuggestedPrep() {
        return suggestedPrep;
    }

    public String getStatusMessage() {
        return statusMessage;
    }
}
