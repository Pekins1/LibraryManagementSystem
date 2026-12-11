package com.prahkel.library.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.prahkel.library.dto.AuthResponse;
import com.prahkel.library.dto.LoginRequest;
import com.prahkel.library.dto.RegisterRequest;
import com.prahkel.library.exception.InvalidCredentialsException;
import com.prahkel.library.exception.MemberAlreadyExistsException;
import com.prahkel.library.model.LibraryMember;
import com.prahkel.library.model.MemberType;
import com.prahkel.library.repository.LibraryMemberRepository;
import com.prahkel.library.security.JwtService;


@ExtendWith(MockitoExtension.class)
public class AuthServiceImplTest {
    @Mock
    private LibraryMemberRepository libraryMemberRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtService jwtService;

    @InjectMocks
    private AuthServiceImpl authService;


    @Test
    void login_shouldReturnTokenWhenCredentialsAreValid() {
        LibraryMember member = new LibraryMember("Giver", "giver@test.com", MemberType.INDIVIDUAL);
        member.setId(1L);
        member.setPasswordHash("stored-hash");

        when(libraryMemberRepository.findByEmailIgnoreCase("giver@test.com")).thenReturn(Optional.of(member));
        when(passwordEncoder.matches("password123", "stored-hash")).thenReturn(true);
        when(jwtService.generateToken(member)).thenReturn("token-123");

        AuthResponse result = authService.login(new LoginRequest("giver@test.com","password123"));

        assertThat(result.token()).isEqualTo("token-123");
        assertThat(result.memberId()).isEqualTo(1L);
        assertThat(result.email()).isEqualTo("giver@test.com");
        assertThat(result.type()).isEqualTo(MemberType.INDIVIDUAL);

        verify(passwordEncoder).matches("password123", "stored-hash");
        verify(jwtService).generateToken(member);
    }

    @Test
    void login_shouldRejectUnknownEmailWithGenericMessage() {
        when(libraryMemberRepository.findByEmailIgnoreCase("missing@test.com"))
            .thenReturn(Optional.empty());

        assertThatThrownBy(() ->
            authService.login(new LoginRequest("missing@test.com", "password123")))
            .isInstanceOf(InvalidCredentialsException.class)
            .hasMessage("Invalid email or password.");

        verify(passwordEncoder, never()).matches(any(), any());
        verify(jwtService, never()).generateToken(any());
    }

    @Test
    void login_shouldRejectWrongPasswordWithGenericMessage() {
        LibraryMember member = new LibraryMember("Giver", "giver@test.com", MemberType.INDIVIDUAL);
        member.setPasswordHash("stored-hash");

        when(libraryMemberRepository.findByEmailIgnoreCase("giver@test.com"))
            .thenReturn(Optional.of(member));
        when(passwordEncoder.matches("wrong-password", "stored-hash")).thenReturn(false);

        assertThatThrownBy(() ->
            authService.login(new LoginRequest("giver@test.com", "wrong-password")))
            .isInstanceOf(InvalidCredentialsException.class)
            .hasMessage("Invalid email or password.");

        verify(jwtService, never()).generateToken(any());
    }

    @Test
    void login_shouldRejectMemberWithoutPasswordHash() {
        LibraryMember member = new LibraryMember("Giver", "giver@test.com", MemberType.INDIVIDUAL);

        when(libraryMemberRepository.findByEmailIgnoreCase("giver@test.com"))
            .thenReturn(Optional.of(member));

        assertThatThrownBy(() ->
            authService.login(new LoginRequest("giver@test.com", "password123")))
            .isInstanceOf(InvalidCredentialsException.class)
            .hasMessage("Invalid email or password.");

        verify(passwordEncoder, never()).matches(any(), any());
        verify(jwtService, never()).generateToken(any());
    }

    @Test
    void register_shouldHashPasswordAndSaveMember() {
        RegisterRequest request = new RegisterRequest(
            "Giver",
            "giver@test.com",
            "password123",
            MemberType.INDIVIDUAL
        );

        when(libraryMemberRepository.existsByEmailIgnoreCase("giver@test.com")).thenReturn(false);
        when(passwordEncoder.encode("password123")).thenReturn("stored-hash");
        when(libraryMemberRepository.saveAndFlush(any(LibraryMember.class)))
            .thenAnswer(invocation -> invocation.getArgument(0));

        LibraryMember result = authService.register(request);

        assertThat(result.getName()).isEqualTo("Giver");
        assertThat(result.getEmail()).isEqualTo("giver@test.com");
        assertThat(result.getType()).isEqualTo(MemberType.INDIVIDUAL);
        assertThat(result.getPasswordHash()).isEqualTo("stored-hash");
        assertThat(result.getPasswordHash()).isNotEqualTo("password123");

        verify(passwordEncoder).encode("password123");
        verify(libraryMemberRepository).saveAndFlush(any(LibraryMember.class));
    }

    @Test
    void register_shouldRejectExistingEmail() {
        RegisterRequest request = new RegisterRequest(
            "Giver",
            "giver@test.com",
            "password123",
            MemberType.INDIVIDUAL
        );

        when(libraryMemberRepository.existsByEmailIgnoreCase("giver@test.com")).thenReturn(true);

        assertThatThrownBy(() -> authService.register(request))
            .isInstanceOf(MemberAlreadyExistsException.class);

        verify(passwordEncoder, never()).encode(any());
        verify(libraryMemberRepository, never()).saveAndFlush(any());
    }

    @Test
    void register_shouldConvertConcurrentEmailConflictToMemberAlreadyExists() {
        RegisterRequest request = new RegisterRequest(
            "Giver",
            "giver@test.com",
            "password123",
            MemberType.INDIVIDUAL
        );

        when(libraryMemberRepository.existsByEmailIgnoreCase("giver@test.com")).thenReturn(false);
        when(passwordEncoder.encode("password123")).thenReturn("stored-hash");
        when(libraryMemberRepository.saveAndFlush(any(LibraryMember.class)))
            .thenThrow(new DataIntegrityViolationException("duplicate email"));

        assertThatThrownBy(() -> authService.register(request))
            .isInstanceOf(MemberAlreadyExistsException.class)
            .hasMessage("A member with Email: giver@test.com already exists.");
    }

}
