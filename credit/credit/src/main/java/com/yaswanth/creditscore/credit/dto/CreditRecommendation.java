package com.yaswanth.creditscore.credit.dto;

public class CreditRecommendation {
    private final String title;
    private final String priority;
    private final String impact;
    private final String reason;
    private final String actionableStep;

    public CreditRecommendation(String title, String priority, String impact, String reason, String actionableStep) {
        this.title = title;
        this.priority = priority;
        this.impact = impact;
        this.reason = reason;
        this.actionableStep = actionableStep;
    }

    public String getTitle() { return title; }
    public String getPriority() { return priority; }
    public String getImpact() { return impact; }
    public String getReason() { return reason; }
    public String getActionableStep() { return actionableStep; }
}
