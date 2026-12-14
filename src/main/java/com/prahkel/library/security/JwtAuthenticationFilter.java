package com.prahkel.library.security;

import java.io.IOException;
import java.util.List;


import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import org.springframework.web.filter.OncePerRequestFilter;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;


@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter{
    
    private final JwtService jwtService;

    public JwtAuthenticationFilter (JwtService jwtService){
        this.jwtService = jwtService;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
            HttpServletResponse response, FilterChain filterChain) throws ServletException, IOException{
            String header = request.getHeader("Authorization");
            if (header != null && header.startsWith("Bearer ")) {
                try{ 
                    Claims claims = jwtService.parseToken(header.substring((7)));
                    String role = claims.get("role", String.class); // INDIVIDUAL OR ORGANIZATION, set by generateToken
                    var authentication = new UsernamePasswordAuthenticationToken(
                        Long.valueOf(claims.getSubject()), null,
                        List.of(new SimpleGrantedAuthority("ROLE_" + role)));
                    SecurityContextHolder.getContext().setAuthentication(authentication);
                } catch (JwtException | IllegalArgumentException ex) {
                    // Expired or malformed token: leave the request unauthenticated
                    // and let the chain produce the 401. Never let a bad token become a 500.
                    SecurityContextHolder.clearContext();
                }
            }
            // No header at all: also do nothing — the chain itself produces the 401.
            filterChain.doFilter(request, response);

    }

}

