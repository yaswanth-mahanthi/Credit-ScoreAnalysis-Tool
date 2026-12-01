package com.yaswanth.creditscore.credit.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import com.yaswanth.creditscore.credit.dto.CreditScoreUpdatedEvent;
import com.yaswanth.creditscore.credit.entity.CreditScore;

@Service
public class CreditScoreEventPublisher {
    private static final Logger log = LoggerFactory.getLogger(CreditScoreEventPublisher.class);
    private final KafkaTemplate<Object, Object> kafkaTemplate;
    private final boolean enabled;

    public CreditScoreEventPublisher(KafkaTemplate<Object, Object> kafkaTemplate,
            @Value("${score.events.enabled:false}") boolean enabled) {
        this.kafkaTemplate = kafkaTemplate;
        this.enabled = enabled;
    }

    public void publish(CreditScore score) {
        if (!enabled) {
            return;
        }
        CreditScoreUpdatedEvent event = new CreditScoreUpdatedEvent(score.getUserId(), score.getScore(),
                score.getLastUpdated());
        try {
            kafkaTemplate.send("credit-score-updates", Integer.toString(score.getUserId()), event)
                    .whenComplete((result, error) -> {
                        if (error != null) {
                            log.warn("Could not publish credit score update for user {}", score.getUserId(), error);
                        }
                    });
        } catch (Exception exception) {
            log.warn("Credit score was saved, but its Kafka update could not be published", exception);
        }
    }
}
