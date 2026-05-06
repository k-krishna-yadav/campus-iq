package com.campusiq.dto;

public class CampusIqScore {

    private final int score;
    private final String level;
    private final long participationCount;
    private final long diversityCount;
    private final long consistencyCount;

    public CampusIqScore(
        int score,
        String level,
        long participationCount,
        long diversityCount,
        long consistencyCount
    ) {
        this.score = score;
        this.level = level;
        this.participationCount = participationCount;
        this.diversityCount = diversityCount;
        this.consistencyCount = consistencyCount;
    }

    public int getScore() {
        return score;
    }

    public String getLevel() {
        return level;
    }

    public long getParticipationCount() {
        return participationCount;
    }

    public long getDiversityCount() {
        return diversityCount;
    }

    public long getConsistencyCount() {
        return consistencyCount;
    }
}
