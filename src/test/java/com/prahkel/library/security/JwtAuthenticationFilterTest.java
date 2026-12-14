package com.prahkel.library.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import com.prahkel.library.model.LibraryMember;
import com.prahkel.library.model.MemberType;

import jakarta.servlet.FilterChain;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

class JwtAuthenticationFilterTest {

    private static final String SECRET =
        "this-is-a-long-test-secret-key-for-jwt-signing";

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void doFilterInternal_shouldSetAuthenticationForValidToken() throws Exception{
        Clock clock = Clock.fixed(Instant.parse("2026-12-11T17:00:00Z"), ZoneOffset.UTC);
        JwtService jwtService = new JwtService(SECRET, 60, clock);;
        JwtAuthenticationFilter filter = new JwtAuthenticationFilter(jwtService);

        LibraryMember member = new LibraryMember("Giver", "giver@test.com", MemberType.INDIVIDUAL);
        member.setId(42L);
        String token = jwtService.generateToken(member);

        HttpServletRequest request = mock(HttpServletRequest.class);
        HttpServletResponse response = mock(HttpServletResponse.class);
        FilterChain chain = mock(FilterChain.class);

        when(request.getHeader("Authorization")).thenReturn("Bearer " + token);

        filter.doFilter(request, response, chain);

        var authentication = SecurityContextHolder.getContext().getAuthentication();
        assertThat(authentication).isNotNull();
        assertThat(authentication.getPrincipal()).isEqualTo(42L);
        assertThat(authentication.getAuthorities()).extracting(GrantedAuthority::getAuthority)
            .containsExactly("ROLE_INDIVIDUAL");
        verify(chain).doFilter(request, response);
    }


    @Test
    void doFilterInternal_shouldContinueUnauthenticatedWhenAuthorizationHeaderIsMissing() throws Exception{
        Clock clock = Clock.fixed(Instant.parse("2026-12-11T17:00:00Z"), ZoneOffset.UTC);
        JwtService jwtService = new JwtService(SECRET, 60, clock);;
        JwtAuthenticationFilter filter = new JwtAuthenticationFilter(jwtService);

        HttpServletRequest request = mock(HttpServletRequest.class);
        HttpServletResponse response = mock(HttpServletResponse.class);
        FilterChain chain = mock(FilterChain.class);

        when(request.getHeader("Authorization")).thenReturn(null);

        filter.doFilter(request, response, chain);
        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        verify(chain).doFilter(request, response);
    }

    @Test
    void doFilterInternal_shouldContinueUnauthenticatedWhenTokenIsExpired() throws Exception{
        Instant issuedAt =  Instant.parse("2026-12-11T17:00:00Z");
        JwtService generationService = new JwtService(SECRET, 60, Clock.fixed(
            issuedAt, ZoneOffset.UTC)
        );

        LibraryMember member = new LibraryMember("Giver", "giver@test.com", MemberType.INDIVIDUAL);
        member.setId(42L);
        String token = generationService.generateToken(member);
        
        JwtService parsingService = new JwtService(
        SECRET, 60, Clock.fixed(issuedAt.plusSeconds(61 * 60), ZoneOffset.UTC));

        JwtAuthenticationFilter filter = new JwtAuthenticationFilter(parsingService);

        HttpServletRequest request = mock(HttpServletRequest.class);
        HttpServletResponse response = mock(HttpServletResponse.class);
        FilterChain chain = mock(FilterChain.class);

        when(request.getHeader("Authorization")).thenReturn("Bearer " + token);

        filter.doFilter(request, response, chain);
        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        verify(chain).doFilter(request, response);
    }
    
    @Test
    void doFilterInternal_shouldContinueUnauthenticatedWhenTokenIsGarbage() throws Exception {
        Clock clock = Clock.fixed(
            Instant.parse("2026-12-11T17:00:00Z"), ZoneOffset.UTC);
        JwtService jwtService = new JwtService(SECRET, 60, clock);
        JwtAuthenticationFilter filter = new JwtAuthenticationFilter(jwtService);

        HttpServletRequest request = mock(HttpServletRequest.class);
        HttpServletResponse response = mock(HttpServletResponse.class);
        FilterChain chain = mock(FilterChain.class);
        when(request.getHeader("Authorization")).thenReturn("Bearer not-a-token");

        filter.doFilter(request, response, chain);

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        verify(chain).doFilter(request, response);
    }
}