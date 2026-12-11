package com.prahkel.library.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import org.junit.jupiter.api.Test;

import com.prahkel.library.model.LibraryMember;
import com.prahkel.library.model.MemberType;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;

class JwtServiceTest {
    private static final String SECRET =
        "this-is-a-long-test-secret-key-for-jwt-signing";

    @Test
    void generateToken_shouldCreateTokenWithMemberClaims() {
        Clock clock = Clock.fixed(
            Instant.parse("2026-12-10T17:00:00Z"),
            ZoneOffset.UTC
        );
        JwtService jwtService = new JwtService(SECRET, 60, clock);

        LibraryMember member = new LibraryMember(
            "Giver",
            "giver@test.com",
            MemberType.INDIVIDUAL
        );
        member.setId(42L);

        String token = jwtService.generateToken(member);
        Claims claims = jwtService.parseToken(token);

        assertThat(claims.getSubject()).isEqualTo("42");
        assertThat(claims.get("email", String.class)).isEqualTo("giver@test.com");
        assertThat(claims.get("role", String.class)).isEqualTo("INDIVIDUAL");
    }

    @Test
    void parseToken_shouldRejectExpiredToken() {
        Instant issuedAt = Instant.parse("2026-12-10T17:00:00Z");
        JwtService generationService = new JwtService(
            SECRET,
            60,
            Clock.fixed(issuedAt, ZoneOffset.UTC)
        );

        LibraryMember member = new LibraryMember(
            "Giver",
            "giver@test.com",
            MemberType.INDIVIDUAL
        );
        member.setId(42L);

        String token = generationService.generateToken(member);

        JwtService parsingService = new JwtService(
            SECRET,
            60,
            Clock.fixed(issuedAt.plusSeconds(61 * 60), ZoneOffset.UTC)
        );

        assertThatThrownBy(() -> parsingService.parseToken(token))
            .isInstanceOf(ExpiredJwtException.class);
    }
}
