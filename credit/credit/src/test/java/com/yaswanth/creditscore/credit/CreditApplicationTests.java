package com.yaswanth.creditscore.credit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.boot.test.context.SpringBootTest;

import com.auth0.jwt.JWT;
import com.auth0.jwt.algorithms.Algorithm;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class CreditApplicationTests {

	@Autowired
	private TestRestTemplate restTemplate;

	@Autowired
	private ObjectMapper objectMapper;

	@Test
	void contextLoads() {
	}

	@Test
	void readinessRequiresDatabaseButNotOptionalLocalServices() {
		ResponseEntity<String> response = restTemplate.getForEntity("/actuator/health/readiness", String.class);

		assertEquals(HttpStatus.OK, response.getStatusCode());
		assertTrue(response.getBody().contains("\"status\":\"UP\""));
	}

	@Test
	void scoreCanBeReadAfterCalculationForTheSameAuthenticatedUser() throws Exception {
		int userId = Math.abs((int) (System.nanoTime() % 1_000_000_000)) + 1;
		String token = JWT.create()
				.withSubject("score-test-user")
				.withClaim("userId", userId)
				.withClaim("role", "USER")
				.withIssuedAt(Instant.now())
				.withExpiresAt(Instant.now().plusSeconds(60))
				.sign(Algorithm.HMAC256("local-dev-jwt-secret-key-change-in-prod-2026"));
		HttpHeaders headers = new HttpHeaders();
		headers.setBearerAuth(token);
		headers.setContentType(MediaType.APPLICATION_JSON);
		String requestBody = """
				{"onTimePayments":12,"latePayments":0,"creditUtilization":10.0,"accountAgeMonths":60}
				""";

		ResponseEntity<String> beforeCalculation = restTemplate.exchange(
				"/score/me", HttpMethod.GET, new HttpEntity<>(headers), String.class);
		ResponseEntity<String> calculated = restTemplate.exchange(
				"/score/me/calculate", HttpMethod.POST, new HttpEntity<>(requestBody, headers), String.class);
		ResponseEntity<String> latest = restTemplate.exchange(
				"/score/me", HttpMethod.GET, new HttpEntity<>(headers), String.class);

		assertEquals(HttpStatus.NOT_FOUND, beforeCalculation.getStatusCode());
		assertEquals(HttpStatus.CREATED, calculated.getStatusCode());
		assertEquals(HttpStatus.OK, latest.getStatusCode());
		JsonNode savedScore = objectMapper.readTree(calculated.getBody());
		JsonNode latestScore = objectMapper.readTree(latest.getBody());
		assertEquals(savedScore.path("userId").asInt(), latestScore.path("userId").asInt());
		assertEquals(savedScore.path("score").asLong(), latestScore.path("score").asLong());
	}
}
