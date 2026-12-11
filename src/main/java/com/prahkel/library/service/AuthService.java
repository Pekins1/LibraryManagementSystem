package com.prahkel.library.service;

import com.prahkel.library.dto.AuthResponse;
import com.prahkel.library.dto.LoginRequest;
import com.prahkel.library.dto.RegisterRequest;
import com.prahkel.library.model.LibraryMember;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

public interface AuthService {
    LibraryMember register(@Valid @NotNull RegisterRequest request);
    AuthResponse login(@Valid @NotNull LoginRequest request);
} 
