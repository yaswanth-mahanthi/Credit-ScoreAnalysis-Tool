package com.yaswanth.creditscore.userms.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.yaswanth.creditscore.userms.entity.User;

public interface UserRepository extends JpaRepository<User, Long> {
    User findByUsername(String username);
}

