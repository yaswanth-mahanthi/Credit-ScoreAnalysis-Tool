package com.yaswanth.creditscore.credit.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.yaswanth.creditscore.credit.entity.CreditScore;

public interface CreditScoreRepository extends JpaRepository<CreditScore, Integer> {
    List<CreditScore> findByUserIdOrderByIdDesc(int userId);
    CreditScore findTopByUserIdOrderByDateDescIdDesc(int userId);
}
