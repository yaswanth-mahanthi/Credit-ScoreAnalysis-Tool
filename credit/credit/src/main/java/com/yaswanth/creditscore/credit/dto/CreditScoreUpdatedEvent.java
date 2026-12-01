package com.yaswanth.creditscore.credit.dto;

import java.time.LocalDateTime;

public record CreditScoreUpdatedEvent(int userId, Long score, LocalDateTime recordedAt) {}
