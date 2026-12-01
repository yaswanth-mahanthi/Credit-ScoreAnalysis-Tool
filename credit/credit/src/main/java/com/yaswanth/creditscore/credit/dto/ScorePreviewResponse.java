package com.yaswanth.creditscore.credit.dto;

public class ScorePreviewResponse {
    private final long estimatedScore;
    private final Long currentScore;
    private final Long pointsDelta;

    public ScorePreviewResponse(long estimatedScore, Long currentScore, Long pointsDelta) {
        this.estimatedScore = estimatedScore;
        this.currentScore = currentScore;
        this.pointsDelta = pointsDelta;
    }

    public long getEstimatedScore() { return estimatedScore; }
    public Long getCurrentScore() { return currentScore; }
    public Long getPointsDelta() { return pointsDelta; }
}
