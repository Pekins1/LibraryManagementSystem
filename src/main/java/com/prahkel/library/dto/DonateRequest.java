package com.prahkel.library.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record DonateRequest(
    @NotNull 
    @Positive 
    Long copyId,

    @NotNull 
    @Positive 
    Long recipientMemberId
) {
} 
