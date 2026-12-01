package com.yaswanth.creditscore.userms.service;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.yaswanth.creditscore.userms.dto.RegisterRequest;
import com.yaswanth.creditscore.userms.dto.UserDTO;
import com.yaswanth.creditscore.userms.entity.User;
import com.yaswanth.creditscore.userms.repository.UserRepository;

@Service
public class UserService implements UserDetailsService {
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public UserDTO register(RegisterRequest request) {
        String username = request.getUsername().trim();
        String email = request.getEmail().trim().toLowerCase();
        if (username.length() < 3 || username.length() > 40) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Username must contain 3 to 40 characters");
        }
        if (userRepository.existsByUsername(username)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Username is already in use");
        }
        if (userRepository.existsByEmail(email)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email is already in use");
        }

        User user = new User();
        user.setUsername(username);
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        // Public registration never accepts a role from the request.
        user.setRole("USER");
        return toDto(userRepository.save(user));
    }

    public UserDTO login(String usernameOrEmail, String password) {
        User user = findByLoginIdentifier(usernameOrEmail);
        return user != null && passwordEncoder.matches(password, user.getPassword()) ? toDto(user) : null;
    }

    public UserDTO findByUsername(String username) {
        User user = userRepository.findByUsername(username);
        if (user == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found");
        }
        return toDto(user);
    }

    @Override
    public UserDetails loadUserByUsername(String username) {
        User user = findByLoginIdentifier(username);
        if (user == null) {
            throw new UsernameNotFoundException("User not found");
        }
        return org.springframework.security.core.userdetails.User.withUsername(user.getUsername())
                .password(user.getPassword())
                .authorities("ROLE_" + user.getRole())
                .build();
    }

    private User findByLoginIdentifier(String identifier) {
        String normalized = identifier.trim();
        User user = userRepository.findByUsername(normalized);
        return user != null ? user : userRepository.findByEmail(normalized.toLowerCase());
    }

    private UserDTO toDto(User user) {
        return new UserDTO(user.getId(), user.getUsername(), user.getEmail(), user.getRole());
    }
}
