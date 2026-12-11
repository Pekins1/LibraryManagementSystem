package com.prahkel.library.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.prahkel.library.dto.AuthResponse;
import com.prahkel.library.dto.LoginRequest;
import com.prahkel.library.dto.MemberResponse;
import com.prahkel.library.dto.RegisterRequest;
import com.prahkel.library.model.LibraryMember;
import com.prahkel.library.service.AuthService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {
    
    private final AuthService authService;

    public AuthController(AuthService authService){
        this.authService = authService;
    }

    @PostMapping("/register")
    public ResponseEntity<MemberResponse> register(@Valid @RequestBody RegisterRequest request){
        LibraryMember saved = authService.register(request);
        return ResponseEntity
            .status(HttpStatus.CREATED)
            .body(MemberResponse.from(saved)
        );
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request){
        return ResponseEntity.ok(authService.login(request));
    }
}
