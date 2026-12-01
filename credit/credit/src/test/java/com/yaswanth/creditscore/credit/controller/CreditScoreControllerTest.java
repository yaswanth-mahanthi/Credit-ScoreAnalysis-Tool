package com.yaswanth.creditscore.credit.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;

import com.yaswanth.creditscore.credit.service.CreditInsightService;
import com.yaswanth.creditscore.credit.service.CreditScoreService;

class CreditScoreControllerTest {

    @Test
    void returnsNotFoundWhenAuthenticatedUserHasNoScore() {
        CreditScoreService scoreService = mock(CreditScoreService.class);
        CreditInsightService insightService = mock(CreditInsightService.class);
        when(scoreService.getLatest(42)).thenReturn(Optional.empty());
        var controller = new CreditScoreController(scoreService, insightService);
        var authentication = new UsernamePasswordAuthenticationToken(42, null);

        var response = controller.getMyScore(authentication);

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
    }
}
