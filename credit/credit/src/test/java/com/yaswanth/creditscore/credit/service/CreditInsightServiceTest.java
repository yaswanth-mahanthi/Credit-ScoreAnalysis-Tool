package com.yaswanth.creditscore.credit.service;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.springframework.web.reactive.function.client.WebClient;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.yaswanth.creditscore.credit.entity.CreditScore;

class CreditInsightServiceTest {
    @Test
    void usesStableRuleBasedGuidanceWhenNoProviderKeyIsConfigured() {
        CreditInsightService service = new CreditInsightService(
                WebClient.builder().build(), new ObjectMapper(), "", "", "");

        var result = service.forScore(new CreditScore(3, 560L, "2026-01-01"));

        assertEquals("rules", result.getSource());
        assertEquals(3, result.getRecommendations().size());
        assertEquals("Protect payment history", result.getRecommendations().get(0).getTitle());
        assertEquals("HIGH", result.getRecommendations().get(0).getPriority());
        assertEquals("Set reminders or automatic minimum payments for every due date.",
                result.getRecommendations().get(0).getActionableStep());
    }
}
