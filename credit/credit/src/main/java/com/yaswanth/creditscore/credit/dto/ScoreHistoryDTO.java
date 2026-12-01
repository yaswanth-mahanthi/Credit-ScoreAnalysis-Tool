package com.yaswanth.creditscore.credit.dto;

public class ScoreHistoryDTO {
    private Long score;
    private String date;

    public ScoreHistoryDTO(Long score, String date) {
        this.score = score;
        this.date = date;
    }

    public Long getScore() { return score; }
    public String getDate() { return date; }
}
