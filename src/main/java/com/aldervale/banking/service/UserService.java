package com.aldervale.banking.service;

import com.aldervale.banking.dto.RegisterRequest;
import com.aldervale.banking.dto.UserResponse;
import com.aldervale.banking.entity.Role;
import com.aldervale.banking.entity.User;
import com.aldervale.banking.exception.EmailAlreadyUsedException;
import com.aldervale.banking.exception.ResourceNotFoundException;
import com.aldervale.banking.repository.UserRepository;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Locale;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserService {

    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final Clock clock;

    public UserService(UserRepository users, PasswordEncoder passwordEncoder, Clock clock) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.clock = clock;
    }

    @Transactional
    public UserResponse register(RegisterRequest request) {
        String email = normalizeEmail(request.email());
        if (users.existsByEmail(email)) {
            throw new EmailAlreadyUsedException();
        }
        User user = new User(request.fullName().trim(), email, passwordEncoder.encode(request.password()),
                Role.CUSTOMER, LocalDateTime.now(clock));
        try {
            return UserResponse.from(users.saveAndFlush(user));
        } catch (DataIntegrityViolationException ex) {
            // Another request registered the same email between the check and the insert.
            throw new EmailAlreadyUsedException();
        }
    }

    @Transactional(readOnly = true)
    public UserResponse getProfile(String email) {
        return users.findByEmail(email)
                .map(UserResponse::from)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }

    public static String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
