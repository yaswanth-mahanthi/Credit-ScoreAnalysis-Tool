package com.yaswanth.creditscore.userms.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.yaswanth.creditscore.userms.dto.RegisterRequest;
import com.yaswanth.creditscore.userms.dto.UserDTO;
import com.yaswanth.creditscore.userms.entity.User;
import com.yaswanth.creditscore.userms.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {
    @Mock
    private UserRepository userRepository;
    @Mock
    private PasswordEncoder passwordEncoder;
    @InjectMocks
    private UserService userService;

    @Test
    void publicRegistrationAlwaysCreatesAUserRoleAndHashesThePassword() {
        RegisterRequest request = new RegisterRequest();
        request.setUsername("sample");
        request.setEmail("SAMPLE@example.com");
        request.setPassword("some-long-password");
        when(passwordEncoder.encode(request.getPassword())).thenReturn("hashed-value");
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> {
            User saved = invocation.getArgument(0);
            saved.setId(7L);
            return saved;
        });

        var result = userService.register(request);

        assertEquals("USER", result.getRole());
        assertEquals(7L, result.getId());
        verify(passwordEncoder).encode(request.getPassword());
    }

    @Test
    void loginChecksTheSubmittedPasswordAgainstTheStoredPasswordHash() {
        User user = new User();
        user.setId(7L);
        user.setUsername("sample");
        user.setEmail("sample@example.com");
        user.setPassword("bcrypt-hash");
        user.setRole("USER");
        when(userRepository.findByUsername("sample")).thenReturn(user);
        when(passwordEncoder.matches("wrong-password", "bcrypt-hash")).thenReturn(false);

        UserDTO result = userService.login("sample", "wrong-password");

        assertNull(result);
        verify(passwordEncoder).matches("wrong-password", "bcrypt-hash");
    }
}
