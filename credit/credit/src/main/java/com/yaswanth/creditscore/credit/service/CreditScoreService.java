package com.yaswanth.creditscore.credit.service;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.yaswanth.creditscore.credit.dto.CreditProfileRequest;
import com.yaswanth.creditscore.credit.dto.CreditScoreDTO;
import com.yaswanth.creditscore.credit.dto.ScorePreviewResponse;
import com.yaswanth.creditscore.credit.dto.ScoreHistoryDTO;
import com.yaswanth.creditscore.credit.entity.CreditScore;
import com.yaswanth.creditscore.credit.repository.CreditScoreRepository;

@Service
public class CreditScoreService {
    private static final Logger log = LoggerFactory.getLogger(CreditScoreService.class);
    private final CreditScoreRepository repository;
    private final RedisTemplate<String, Object> redisTemplate;
    private final CreditScoreEventPublisher eventPublisher;

    public CreditScoreService(CreditScoreRepository repository, RedisTemplate<String, Object> redisTemplate,
            CreditScoreEventPublisher eventPublisher) {
        this.repository = repository;
        this.redisTemplate = redisTemplate;
        this.eventPublisher = eventPublisher;
    }

    public Optional<CreditScoreDTO> getLatest(int userId) {
        String key = cacheKey(userId);
        try {
            Object cached = redisTemplate.opsForValue().get(key);
            if (cached instanceof CreditScore score) {
                return Optional.of(toDto(score));
            }
        } catch (Exception exception) {
            log.warn("Credit score cache read failed; reading from the database", exception);
        }

        CreditScore score = repository.findTopByUserIdOrderByDateDescIdDesc(userId);
        if (score == null) {
            return Optional.empty();
        }
        cache(key, score);
        return Optional.of(toDto(score));
    }

    public CreditScoreDTO calculate(int userId, CreditProfileRequest profile) {
        long scoreValue = estimateScore(profile);
        CreditScore score = new CreditScore(userId, scoreValue, LocalDate.now().toString());
        score = repository.save(score);
        cache(cacheKey(userId), score);
        eventPublisher.publish(score);
        return toDto(score);
    }

    public ScorePreviewResponse preview(int userId, CreditProfileRequest profile) {
        long estimatedScore = estimateScore(profile);
        Long currentScore = getLatest(userId).map(CreditScoreDTO::getScore).orElse(null);
        Long pointsDelta = currentScore == null ? null : estimatedScore - currentScore;
        return new ScorePreviewResponse(estimatedScore, currentScore, pointsDelta);
    }

    private long estimateScore(CreditProfileRequest profile) {
        long totalPayments = (long) profile.getOnTimePayments() + profile.getLatePayments();
        double paymentHistory = totalPayments == 0 ? 0.5
                : (double) profile.getOnTimePayments() / totalPayments;
        double utilization = 1.0 - Math.min(profile.getCreditUtilization(), 100.0) / 100.0;
        double accountAge = Math.min(profile.getAccountAgeMonths(), 120) / 120.0;
        double latePaymentFactor = totalPayments == 0 ? 0.5
                : 1.0 - (double) profile.getLatePayments() / totalPayments;

        return Math.round(300 + 550 * (paymentHistory * 0.4 + utilization * 0.3
                + accountAge * 0.2 + latePaymentFactor * 0.1));
    }

    public CreditScoreDTO refresh(int userId) {
        CreditScore score = repository.findTopByUserIdOrderByDateDescIdDesc(userId);
        if (score == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "No credit score found");
        }
        score.setDate(LocalDate.now().toString());
        score = repository.save(score);
        cache(cacheKey(userId), score);
        eventPublisher.publish(score);
        return toDto(score);
    }

    public CreditScoreDTO update(int userId, CreditScoreDTO update) {
        if (repository.findTopByUserIdOrderByDateDescIdDesc(userId) == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "No credit score found");
        }
        CreditScore score = new CreditScore(userId, update.getScore(), LocalDate.now().toString());
        score = repository.save(score);
        cache(cacheKey(userId), score);
        eventPublisher.publish(score);
        return toDto(score);
    }

    public List<ScoreHistoryDTO> history(int userId) {
        return repository.findByUserIdOrderByIdDesc(userId).stream()
                .map(score -> new ScoreHistoryDTO(score.getScore(), score.getDate()))
                .collect(Collectors.toList());
    }

    public CreditScore findLatestEntity(int userId) {
        CreditScore score = repository.findTopByUserIdOrderByDateDescIdDesc(userId);
        if (score == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "No credit score found");
        }
        return score;
    }

    public double getAverageCreditScore() {
        return repository.findAll().stream()
                .map(CreditScore::getScore)
                .filter(java.util.Objects::nonNull)
                .mapToLong(Long::longValue)
                .average()
                .orElse(0.0);
    }

    private void cache(String key, CreditScore score) {
        try {
            redisTemplate.opsForValue().set(key, score);
        } catch (Exception exception) {
            log.warn("Credit score cache write failed; score was saved to the database", exception);
        }
    }

    private String cacheKey(int userId) {
        return "credit-score:" + userId;
    }

    private CreditScoreDTO toDto(CreditScore score) {
        return new CreditScoreDTO(score.getUserId(), score.getScore(), score.getDate());
    }
}
