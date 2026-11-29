package com.prahkel.library.service.impl;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import com.prahkel.library.dto.DonateRequest;
import com.prahkel.library.dto.GiveawayRequest;
import com.prahkel.library.exception.BookCopyNotFoundException;
import com.prahkel.library.exception.BookNotAvailableException;
import com.prahkel.library.exception.MemberNotFoundException;
import com.prahkel.library.model.BookCopy;
import com.prahkel.library.model.BorrowingStatus;
import com.prahkel.library.model.CopyVisibility;
import com.prahkel.library.model.LibraryMember;
import com.prahkel.library.model.MemberType;
import com.prahkel.library.model.OwnershipTransfer;
import com.prahkel.library.model.TransactionType;
import com.prahkel.library.repository.BookCopyRepository;
import com.prahkel.library.repository.BorrowingRepository;
import com.prahkel.library.repository.LibraryMemberRepository;
import com.prahkel.library.repository.OwnershipTransferRepository;
import com.prahkel.library.service.TransferService;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

@Service
@Validated
@Transactional(readOnly = true)
public class TransferServiceImpl implements TransferService{

    private static final List<BorrowingStatus> OPEN_STATUSES = 
            List.of(BorrowingStatus.ACTIVE, BorrowingStatus.OVERDUE);

    private final BookCopyRepository bookCopyRepository;
    private final LibraryMemberRepository libraryMemberRepository;
    private final BorrowingRepository borrowingRepository;
    private final OwnershipTransferRepository ownershipTransferRepository;
    private final Clock clock;

    public TransferServiceImpl(BookCopyRepository bookCopyRepository,
                                LibraryMemberRepository libraryMemberRepository,
                                BorrowingRepository borrowingRepository,
                                OwnershipTransferRepository ownershipTransferRepository,
                                Clock clock){
        this.bookCopyRepository = bookCopyRepository;
        this.libraryMemberRepository = libraryMemberRepository;
        this.borrowingRepository = borrowingRepository;
        this.ownershipTransferRepository = ownershipTransferRepository;
        this.clock = clock;
    }

    @Transactional 
     public OwnershipTransfer giveAway(@Valid @NotNull GiveawayRequest request){
        BookCopy copy = bookCopyRepository.findById(request.copyId())
                .orElseThrow(() -> new BookCopyNotFoundException(
                        "Book copy with ID: " + request.copyId() + " not found."
        ));

        LibraryMember recipient = libraryMemberRepository.findById(request.recipientMemberId())
                .orElseThrow(() -> new MemberNotFoundException(
                        "Member with ID: " + request.recipientMemberId() + " not found."
        ));

        // Guard 1: only an available copy can be given away — never one on loan.
        // existsByBookCopyIdAndStatusIn already exists on BorrowingRepository.
        boolean onLoan = borrowingRepository.existsByBookCopyIdAndStatusIn(copy.getId(), OPEN_STATUSES);
        if(onLoan){
            throw new BookNotAvailableException(
                    "Book copy with ID: " + request.copyId() + 
                    " is currently on loan and cannot be given away.");
        }

        // Guard 2: giving a copy to yourself is a no-op transfer — reject it.
        // Both ids are known here, so this needs no auth.
        LibraryMember giver = copy.getOwner();
        if( giver.getId().equals(recipient.getId())){
            throw new BookNotAvailableException(
                    "Member with ID " + recipient.getId()
                    + " already owns book copy with ID " + request.copyId() + ".");
        }

        // The transfer itself: ownership moves, visibility resets to PRIVATE
        // under the new owner, availability resets to true.
        // A PRIVATE copy CAN be given away — visibility gates borrowing, not giving.
        copy.setOwner(recipient);
        copy.setVisibility(CopyVisibility.PRIVATE);
        copy.setIsAvailable(true);
        bookCopyRepository.save(copy);

        OwnershipTransfer transfer = new OwnershipTransfer(
                copy, giver, recipient,
                TransactionType.GIVEAWAY_DONATION,
                LocalDate.now(clock));
        return ownershipTransferRepository.save(transfer);
    }

    @Transactional 
    public OwnershipTransfer donateToLibrary(@Valid @NotNull DonateRequest request){
        BookCopy copy = bookCopyRepository.findById(request.copyId())
            .orElseThrow(() -> new BookCopyNotFoundException(
                    "Book copy with ID: " + request.copyId() + " not found."));

        LibraryMember recipient = libraryMemberRepository.findById(request.recipientMemberId())
                .orElseThrow(() -> new MemberNotFoundException(
                        "Member with ID: " + request.recipientMemberId() + " not found."));

        // The one new rule: a library donation only goes to an ORGANIZATION.
        // Checked right after the recipient is loaded, before the copy guards.
        if (recipient.getType() != MemberType.ORGANIZATION) {
            throw new BookNotAvailableException(
                    "Member with ID: " + request.recipientMemberId()
                    + " is not an organization and cannot receive a library donation.");
        }

        // Guard 1: only an available copy can be donated — never one on loan.
        boolean onLoan = borrowingRepository.existsByBookCopyIdAndStatusIn(copy.getId(), OPEN_STATUSES);
        if (onLoan) {
            throw new BookNotAvailableException(
                    "Book copy with ID: " + request.copyId()
                    + " is currently on loan and cannot be given away.");
        }

        // Guard 2: donating a copy to yourself is a no-op transfer — reject it.
        LibraryMember giver = copy.getOwner();
        if (giver.getId().equals(recipient.getId())) {
            throw new BookNotAvailableException(
                    "Member with ID " + recipient.getId()
                    + " already owns book copy with ID " + request.copyId() + ".");
        }

        // The transfer itself: ownership moves to the library, visibility resets
        // to PRIVATE under the new owner, availability resets to true.
        copy.setOwner(recipient);
        copy.setVisibility(CopyVisibility.PRIVATE);
        copy.setIsAvailable(true);
        bookCopyRepository.save(copy);

        OwnershipTransfer transfer = new OwnershipTransfer(
                copy, giver, recipient,
                TransactionType.LIBRARY_DONATION,
                LocalDate.now(clock));
        return ownershipTransferRepository.save(transfer);
    }
    
    
}
