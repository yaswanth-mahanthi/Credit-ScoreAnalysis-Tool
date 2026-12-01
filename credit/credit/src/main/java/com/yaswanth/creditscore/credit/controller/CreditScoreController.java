package com.yaswanth.creditscore.credit.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import com.yaswanth.creditscore.credit.dto.CreditInsightResponse;
import com.yaswanth.creditscore.credit.dto.CreditProfileRequest;
import com.yaswanth.creditscore.credit.dto.CreditScoreDTO;
import com.yaswanth.creditscore.credit.dto.ScorePreviewResponse;
import com.yaswanth.creditscore.credit.dto.ScoreHistoryDTO;
import com.yaswanth.creditscore.credit.service.CreditInsightService;
import com.yaswanth.creditscore.credit.service.CreditScoreService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/score")
public class CreditScoreController {
    private final CreditScoreService creditScoreService;
    private final CreditInsightService insightService;

    public CreditScoreController(CreditScoreService creditScoreService, CreditInsightService insightService) {
        this.creditScoreService = creditScoreService;
        this.insightService = insightService;
    }

    @GetMapping("/me")
    public ResponseEntity<CreditScoreDTO> getMyScore(Authentication authentication) {
        return ResponseEntity.of(creditScoreService.getLatest(userId(authentication)));
    }

    @PostMapping("/me/calculate")
    @ResponseStatus(HttpStatus.CREATED)
    public CreditScoreDTO calculateMyScore(@Valid @RequestBody CreditProfileRequest profile, Authentication authentication) {
        return creditScoreService.calculate(userId(authentication), profile);
    }

    @PostMapping("/me/preview")
    public ScorePreviewResponse previewMyScore(@Valid @RequestBody CreditProfileRequest profile, Authentication authentication) {
        return creditScoreService.preview(userId(authentication), profile);
    }

    @PutMapping("/me")
    public CreditScoreDTO updateMyScore(@Valid @RequestBody CreditScoreDTO update, Authentication authentication) {
        return creditScoreService.update(userId(authentication), update);
    }

    @PostMapping("/me/refresh")
    public CreditScoreDTO refreshMyScore(Authentication authentication) {
        return creditScoreService.refresh(userId(authentication));
    }

    @GetMapping("/me/history")
    public List<ScoreHistoryDTO> getMyHistory(Authentication authentication) {
        return creditScoreService.history(userId(authentication));
    }

    @GetMapping("/me/insights")
    public CreditInsightResponse getMyInsights(Authentication authentication) {
        return insightService.forScore(creditScoreService.findLatestEntity(userId(authentication)));
    }

    @GetMapping("/admin/average")
    public double averageScore() {
        return creditScoreService.getAverageCreditScore();
    }

    private int userId(Authentication authentication) {
        Object principal = authentication.getPrincipal();
        if (principal instanceof Number number) {
            return number.intValue();
        }
        throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid access token");
    }
}
