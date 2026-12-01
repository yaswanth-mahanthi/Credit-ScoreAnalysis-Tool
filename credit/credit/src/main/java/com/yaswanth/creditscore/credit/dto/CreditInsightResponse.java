package com.yaswanth.creditscore.credit.dto;

import java.util.List;

public class CreditInsightResponse {
    private final List<CreditRecommendation> recommendations;
    private final String source;

    public CreditInsightResponse(List<CreditRecommendation> recommendations, String source) {
        this.recommendations = recommendations;
        this.source = source;
    }

    public List<CreditRecommendation> getRecommendations() { return recommendations; }
    public String getSource() { return source; }
}
