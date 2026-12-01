package com.yaswanth.creditscore.credit.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import com.yaswanth.creditscore.credit.dto.CreditProfileRequest;
import com.yaswanth.creditscore.credit.entity.CreditScore;
import com.yaswanth.creditscore.credit.repository.CreditScoreRepository;

@ExtendWith(MockitoExtension.class)
class CreditScoreServiceTest {
    @Mock
    private CreditScoreRepository repository;
    @Mock
    private RedisTemplate<String, Object> redisTemplate;
    @Mock
    private ValueOperations<String, Object> valueOperations;
    @Mock
    private CreditScoreEventPublisher eventPublisher;
    @InjectMocks
    private CreditScoreService service;

    @BeforeEach
    void setUp() {
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
    }

    @Test
    void calculatesTheMaximumScoreForAHealthyProfile() {
        when(repository.save(any(CreditScore.class))).thenAnswer(invocation -> invocation.getArgument(0));
        CreditProfileRequest profile = new CreditProfileRequest();
        profile.setOnTimePayments(12);
        profile.setLatePayments(0);
        profile.setCreditUtilization(0.0);
        profile.setAccountAgeMonths(120);

        assertEquals(850, service.calculate(42, profile).getScore());
    }

    @Test
    void calculatesScoreWhenRedisWriteFails() {
        when(repository.save(any(CreditScore.class))).thenAnswer(invocation -> invocation.getArgument(0));
        doThrow(new IllegalArgumentException("Redis serialization failed"))
                .when(valueOperations).set(anyString(), any());
        CreditProfileRequest profile = new CreditProfileRequest();
        profile.setOnTimePayments(12);
        profile.setLatePayments(0);
        profile.setCreditUtilization(0.0);
        profile.setAccountAgeMonths(120);

        assertEquals(850, service.calculate(42, profile).getScore());
    }

    @Test
    void scoreIsScopedToTheAuthenticatedUserId() {
        when(repository.save(any(CreditScore.class))).thenAnswer(invocation -> invocation.getArgument(0));
        CreditProfileRequest profile = new CreditProfileRequest();
        profile.setOnTimePayments(1);
        profile.setLatePayments(2);
        profile.setCreditUtilization(100.0);
        profile.setAccountAgeMonths(0);

        assertEquals(42, service.calculate(42, profile).getUserId());
    }

    @Test
    void returnsEmptyWhenUserHasNoSavedScore() {
        when(repository.findTopByUserIdOrderByDateDescIdDesc(42)).thenReturn(null);

        assertTrue(service.getLatest(42).isEmpty());
    }

    @Test
    void loadsLatestScoreWhenRedisReadAndWriteFail() {
        CreditScore score = new CreditScore(42, 720L, "2026-12-01");
        score.setLastUpdated(LocalDateTime.of(2026, 12, 1, 10, 30));
        when(valueOperations.get("credit-score:42"))
                .thenThrow(new IllegalArgumentException("Redis deserialization failed"));
        when(repository.findTopByUserIdOrderByDateDescIdDesc(42)).thenReturn(score);
        doThrow(new IllegalArgumentException("Redis serialization failed"))
                .when(valueOperations).set(anyString(), any());

        assertEquals(720, service.getLatest(42).orElseThrow().getScore());
    }

    @Test
    void previewsScoreDeltaWithoutSaving() {
        when(repository.findTopByUserIdOrderByDateDescIdDesc(42))
                .thenReturn(new CreditScore(42, 700L, "2026-01-01"));
        CreditProfileRequest profile = new CreditProfileRequest();
        profile.setOnTimePayments(12);
        profile.setLatePayments(0);
        profile.setCreditUtilization(0.0);
        profile.setAccountAgeMonths(120);

        var preview = service.preview(42, profile);

        assertEquals(850, preview.getEstimatedScore());
        assertEquals(700, preview.getCurrentScore());
        assertEquals(150, preview.getPointsDelta());
        verify(repository, never()).save(any(CreditScore.class));
    }
}
