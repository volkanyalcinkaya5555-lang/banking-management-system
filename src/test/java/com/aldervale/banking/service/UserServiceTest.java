package com.aldervale.banking.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.aldervale.banking.dto.RegisterRequest;
import com.aldervale.banking.entity.Role;
import com.aldervale.banking.entity.User;
import com.aldervale.banking.exception.EmailAlreadyUsedException;
import com.aldervale.banking.repository.UserRepository;
import java.time.Clock;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository users;

    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder(4);
    private UserService service;

    @BeforeEach
    void setUp() {
        service = new UserService(users, passwordEncoder, Clock.systemUTC());
    }

    @Test
    void storesNormalizedEmailAndHashedPassword() {
        when(users.saveAndFlush(any())).thenAnswer(call -> call.getArgument(0));

        service.register(new RegisterRequest(" Alice Stone ", " Alice@Example.com ", "Secret123"));

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(users).saveAndFlush(captor.capture());
        User saved = captor.getValue();
        assertThat(saved.getFullName()).isEqualTo("Alice Stone");
        assertThat(saved.getEmail()).isEqualTo("alice@example.com");
        assertThat(saved.getRole()).isEqualTo(Role.CUSTOMER);
        assertThat(saved.getPasswordHash()).startsWith("$2").doesNotContain("Secret123");
        assertThat(passwordEncoder.matches("Secret123", saved.getPasswordHash())).isTrue();
    }

    @Test
    void rejectsAnEmailThatIsAlreadyRegistered() {
        when(users.existsByEmail("alice@example.com")).thenReturn(true);

        assertThatThrownBy(() -> service.register(
                new RegisterRequest("Alice Stone", "alice@example.com", "Secret123")))
                .isInstanceOf(EmailAlreadyUsedException.class);
        verify(users, never()).saveAndFlush(any());
    }
}
