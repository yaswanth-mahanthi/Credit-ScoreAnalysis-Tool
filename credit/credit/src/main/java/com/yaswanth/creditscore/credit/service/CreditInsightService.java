package com.yaswanth.creditscore.credit.service;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yaswanth.creditscore.credit.dto.CreditInsightResponse;
import com.yaswanth.creditscore.credit.dto.CreditRecommendation;
import com.yaswanth.creditscore.credit.entity.CreditScore;

@Service
public class CreditInsightService {
    private static final Logger log = LoggerFactory.getLogger(CreditInsightService.class);
    private final WebClient webClient;
    private final ObjectMapper objectMapper;
    private final String apiKey;
    private final String apiUrl;
    private final String model;

    public CreditInsightService(WebClient webClient, ObjectMapper objectMapper,
            @Value("${ai.api-key:}") String apiKey,
            @Value("${ai.api-url:https://api.openai.com/v1/chat/completions}") String apiUrl,
            @Value("${ai.model:gpt-4o-mini}") String model) {
        this.webClient = webClient;
        this.objectMapper = objectMapper;
        this.apiKey = apiKey;
        this.apiUrl = apiUrl;
        this.model = model;
    }

    public CreditInsightResponse forScore(CreditScore score) {
        if (apiKey.isBlank()) {
            return new CreditInsightResponse(ruleBased(score), "rules");
        }

        try {
            String body = webClient.post()
                    .uri(apiUrl)
                    .headers(headers -> headers.setBearerAuth(apiKey))
                    .bodyValue(Map.of(
                            "model", model,
                            "messages", List.of(Map.of("role", "user", "content",
                                    "Return JSON only with a recommendations array. Each item must have title, "
                                            + "priority (HIGH, MEDIUM, or LOW), impact, reason, and actionableStep. "
                                            + "Give up to three practical credit improvement recommendations for a "
                                            + "score of " + score.getScore() + " out of 850. Do not promise outcomes.")),
                            "temperature", 0.2))
                    .retrieve()
                    .bodyToMono(String.class)
                    .block(Duration.ofSeconds(8));
            JsonNode content = objectMapper.readTree(body).at("/choices/0/message/content");
            List<CreditRecommendation> recommendations = parseRecommendations(content);
            if (!recommendations.isEmpty()) {
                return new CreditInsightResponse(recommendations, "ai");
            }
        } catch (Exception exception) {
            log.warn("AI insight provider is unavailable; using local credit guidance");
        }
        return new CreditInsightResponse(ruleBased(score), "rules");
    }

    private List<CreditRecommendation> parseRecommendations(JsonNode content) throws Exception {
        if (!content.isTextual()) {
            return List.of();
        }
        String json = content.asText().trim()
                .replaceFirst("^```(?:json)?\\s*", "")
                .replaceFirst("\\s*```$", "");
        JsonNode items = objectMapper.readTree(json).path("recommendations");
        if (!items.isArray()) {
            return List.of();
        }
        List<CreditRecommendation> result = new ArrayList<>();
        for (JsonNode item : items) {
            String title = item.path("title").asText("").trim();
            String priority = item.path("priority").asText("").trim().toUpperCase();
            String impact = item.path("impact").asText("").trim();
            String reason = item.path("reason").asText("").trim();
            String actionableStep = item.path("actionableStep").asText("").trim();
            if (!title.isBlank() && List.of("HIGH", "MEDIUM", "LOW").contains(priority)
                    && !impact.isBlank() && !reason.isBlank() && !actionableStep.isBlank()) {
                result.add(new CreditRecommendation(title, priority, impact, reason, actionableStep));
            }
            if (result.size() == 3) {
                break;
            }
        }
        return result;
    }

    private List<CreditRecommendation> ruleBased(CreditScore score) {
        long value = score.getScore() == null ? 0 : score.getScore();
        if (value < 600) {
            return List.of(
                    new CreditRecommendation("Protect payment history", "HIGH", "High",
                            "Recent and missed payments can weigh heavily on a credit profile.",
                            "Set reminders or automatic minimum payments for every due date."),
                    new CreditRecommendation("Lower revolving balances", "HIGH", "High",
                            "Using a large share of available credit can hurt a score.",
                            "Aim to keep each card balance below 30% of its limit."),
                    new CreditRecommendation("Pause unnecessary applications", "MEDIUM", "Moderate",
                            "Several applications close together may create multiple hard inquiries.",
                            "Apply only when you need new credit and compare offers first."));
        }
        if (value < 740) {
            return List.of(
                    new CreditRecommendation("Keep utilization modest", "HIGH", "High",
                            "Lower revolving utilization is generally associated with stronger credit profiles.",
                            "Pay down card balances and keep usage below 30% where practical."),
                    new CreditRecommendation("Build a consistent payment record", "HIGH", "High",
                            "Payment history is an important part of most credit scoring models.",
                            "Schedule payments before their due dates and review statements monthly."),
                    new CreditRecommendation("Preserve account age", "LOW", "Long term",
                            "Older accounts can contribute to a longer credit history.",
                            "Keep useful older accounts open when their fees and terms make sense."));
        }
        return List.of(
                new CreditRecommendation("Maintain on-time payments", "HIGH", "High",
                        "A consistent payment record helps preserve a strong credit profile.",
                        "Keep payment reminders active and review account activity each month."),
                new CreditRecommendation("Avoid unnecessary new credit", "MEDIUM", "Moderate",
                        "Opening accounts you do not need can affect inquiries and average account age.",
                        "Compare options first and apply only when new credit serves a clear purpose."),
                new CreditRecommendation("Review reports periodically", "LOW", "Preventive",
                        "Incorrect or unfamiliar report entries can affect your credit information.",
                        "Check your reports and dispute entries that are inaccurate."));
    }
}
