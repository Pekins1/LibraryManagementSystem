package com.prahkel.library.dto;

import java.time.LocalDate;

import com.prahkel.library.model.OwnershipTransfer;
import com.prahkel.library.model.TransactionType;
import com.prahkel.library.model.TransferStatus;
public record OwnershipTransferResponse(
        Long id,
        Long copyId,
        Long fromMemberId,
        Long toMemberId,
        TransactionType type,
        LocalDate transferDate,
        TransferStatus status) {
    public static OwnershipTransferResponse from(OwnershipTransfer transfer){
        return new OwnershipTransferResponse(
            transfer.getId(),
            transfer.getBookCopy().getId(),
            transfer.getFromMember().getId(),
            transfer.getToMember().getId(),
            transfer.getType(),
            transfer.getTransferDate(),
            transfer.getStatus()
        );
    }
} 
