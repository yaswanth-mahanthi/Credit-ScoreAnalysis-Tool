package com.yaswanth.creditscore.credit.config;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

import java.time.LocalDateTime;
import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.Test;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.serializer.RedisSerializer;
import com.yaswanth.creditscore.credit.entity.CreditScore;

class RedisConfigTest {

    @Test
    @SuppressWarnings("unchecked")
    void serializesCreditScoreLocalDateTimeAsIsoText() {
        RedisConnectionFactory connectionFactory = mock(RedisConnectionFactory.class);
        RedisTemplate<String, Object> template = new RedisConfig().redisTemplate(connectionFactory);
        CreditScore score = new CreditScore(42, 720L, "2026-12-01");
        score.setLastUpdated(LocalDateTime.of(2026, 12, 1, 10, 30));

        RedisSerializer<Object> serializer = (RedisSerializer<Object>) template.getValueSerializer();
        String json = new String(serializer.serialize(score), StandardCharsets.UTF_8);

        assertTrue(json.contains("2026-12-01T10:30:00"));
    }
}
