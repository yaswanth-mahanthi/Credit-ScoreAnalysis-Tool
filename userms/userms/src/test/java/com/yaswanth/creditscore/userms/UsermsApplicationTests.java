package com.yaswanth.creditscore.userms;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class UsermsApplicationTests {

	@Autowired
	private TestRestTemplate restTemplate;

	@Test
	void contextLoads() {
	}

	@Test
	void registrationAndLoginReachValidationWithoutAuthentication() throws Exception {
		HttpHeaders headers = new HttpHeaders();
		headers.setContentType(MediaType.APPLICATION_JSON);
		HttpEntity<String> request = new HttpEntity<>("{}", headers);

		ResponseEntity<String> registration = restTemplate.exchange(
				"/users/register", HttpMethod.POST, request, String.class);
		ResponseEntity<String> login = restTemplate.exchange(
				"/users/login", HttpMethod.POST, request, String.class);

		assertEquals(HttpStatus.BAD_REQUEST, registration.getStatusCode());
		assertEquals(HttpStatus.BAD_REQUEST, login.getStatusCode());
	}

	@Test
	void registeredUserCanLogInWithUsernameOrEmailAndPassword() {
		String username = "member" + System.nanoTime();
		String email = username + "@example.com";
		String password = "StrongPass123!";
		HttpHeaders headers = new HttpHeaders();
		headers.setContentType(MediaType.APPLICATION_JSON);

		ResponseEntity<String> registration = restTemplate.postForEntity(
				"/users/register",
				new HttpEntity<>(
						"{\"username\":\"" + username + "\",\"email\":\"" + email
								+ "\",\"password\":\"" + password + "\"}",
						headers),
				String.class);

		assertEquals(HttpStatus.CREATED, registration.getStatusCode());
		assertLoginSucceeds(username, password, headers);
		assertLoginSucceeds(email.toUpperCase(), password, headers);
	}

	@Test
	void optionsPreflightIsPermitted() throws Exception {
		ResponseEntity<String> response = restTemplate.exchange(
				"/users/register", HttpMethod.OPTIONS, HttpEntity.EMPTY, String.class);
		assertEquals(HttpStatus.OK, response.getStatusCode());
	}

	private void assertLoginSucceeds(String usernameOrEmail, String password, HttpHeaders headers) {
		ResponseEntity<String> response = restTemplate.postForEntity(
				"/users/login",
				new HttpEntity<>(
						"{\"username\":\"" + usernameOrEmail + "\",\"password\":\"" + password + "\"}",
						headers),
				String.class);

		assertEquals(HttpStatus.OK, response.getStatusCode());
		assertTrue(response.getBody().contains("\"accessToken\""));
	}
}
