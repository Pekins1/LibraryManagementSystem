package com.prahkel.library.dto;

import com.prahkel.library.model.MemberType;

public record AuthResponse(
    String token,
    Long memberId,
    String email,
    MemberType type
) {}
