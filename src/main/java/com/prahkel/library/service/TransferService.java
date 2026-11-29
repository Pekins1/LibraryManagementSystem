package com.prahkel.library.service;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

import com.prahkel.library.dto.DonateRequest;
import com.prahkel.library.dto.GiveawayRequest;
import com.prahkel.library.model.OwnershipTransfer;

public interface TransferService {

    OwnershipTransfer giveAway(@Valid @NotNull GiveawayRequest request);

    OwnershipTransfer donateToLibrary(@Valid @NotNull DonateRequest request);
}
