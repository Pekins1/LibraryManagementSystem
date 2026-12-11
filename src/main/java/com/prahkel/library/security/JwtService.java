package com.prahkel.library.security;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.temporal.ChronoUnit;
import java.util.Date;

import javax.crypto.SecretKey;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.prahkel.library.model.LibraryMember;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

@Service
public class JwtService {
    
    // HMAC signing key used to create and verify JWT signatures.
    private final SecretKey key;

    // How many minutes a newly generated token remains valid.
    private final long expirationMinates;

    // Clock abstraction used for issued-at and expiration timestamps.
    private final Clock clock;

    /**
     * Creates the JWT service and loads its signing configuration from application properties.
     *
     * @param secret secret used to build the HMAC signing key
     * @param expirationMinutes lifetime of generated tokens in minutes
     * @param clock clock used for token timestamps
     */
    public JwtService(@Value("${app.jwt.secret}") String secret,
                    @Value("${app.jwt.expiration-minutes:60}") long expirationMinutes,
                    Clock clock) {
        // Convert the configured secret into a secure HMAC key for signing JWTs.
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.expirationMinates = expirationMinutes;
        this.clock = clock;
    }

    /**
     * Creates a signed JWT for the supplied library member.
     *
     * The subject identifies the member, custom claims store additional member
     * information, and the issued-at/expiration timestamps define the token lifetime.
     *
     * @param member member whose identity and account details should be included
     * @return a compact, signed JWT string
     */
    public String generateToken(LibraryMember member){
        // Use the configured clock so token timestamps are consistent and testable.
        var now = clock.instant();

        return Jwts.builder()
                // The subject is the member ID and is used to identify the token owner.
                .subject(member.getId().toString())
                // Add the member's email and account role as custom claims.
                .claim("email", member.getEmail())
                .claim("role", member.getType().name()) //INDIVIDUAL or ORGANIZATION
                // Record when the token was issued.
                .issuedAt(Date.from(now))
                // Set the token to expire after the configured number of minutes.
                .expiration(Date.from(now.plus(expirationMinates, ChronoUnit.MINUTES)))
                // Sign the complete payload with the HMAC key.
                .signWith(key)
                // Serialize the header, payload, and signature into a JWT string.
                .compact();
    }

    /**
     * Verifies a token's signature and parses its signed claims.
     *
     * Parsing fails if the token is malformed, was not signed with this service's
     * key, or has otherwise invalid signature data.
     *
     * @param token compact JWT string to verify and parse
     * @return the validated claims contained in the token payload
     * @throws io.jsonwebtoken.JwtException if the token is invalid or cannot be verified
     */
    public Claims parseToken(String token) {
        return Jwts.parser()
                .clock(() -> Date.from(clock.instant()))
                .verifyWith(key)
                .build()
                .parseSignedClaims(token).getPayload();
    }

    /**
     * Reads the library member ID stored in the token's subject claim.
     *
     * @param token signed JWT whose subject contains the member ID
     * @return the member ID
     */
    public Long memberIdFrom(String token){
        return Long.valueOf(parseToken(token).getSubject());
    }
}
