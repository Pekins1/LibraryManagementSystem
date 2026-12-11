package com.prahkel.library.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.prahkel.library.dto.DonateRequest;
import com.prahkel.library.dto.GiveawayRequest;
import com.prahkel.library.exception.BookCopyNotFoundException;
import com.prahkel.library.exception.BookNotAvailableException;
import com.prahkel.library.exception.MemberNotFoundException;
import com.prahkel.library.model.BookCondition;
import com.prahkel.library.model.BorrowingStatus;
import com.prahkel.library.model.CopyVisibility;
import com.prahkel.library.model.BookCopy;
import com.prahkel.library.model.LibraryMember;
import com.prahkel.library.model.MemberType;
import com.prahkel.library.model.OwnershipTransfer;
import com.prahkel.library.model.TransactionType;
import com.prahkel.library.model.TransferStatus;
import com.prahkel.library.repository.BookCopyRepository;
import com.prahkel.library.repository.BorrowingRepository;
import com.prahkel.library.repository.LibraryMemberRepository;
import com.prahkel.library.repository.OwnershipTransferRepository;

@ExtendWith(MockitoExtension.class)
class TransferServiceImplTest {
    @Mock
    private BookCopyRepository bookCopyRepository;
    @Mock
    private LibraryMemberRepository libraryMemberRepository;
    @Mock
    private BorrowingRepository borrowingRepository;
    @Mock
    private OwnershipTransferRepository ownershipTransferRepository;

    private Clock clock;

    private TransferServiceImpl transferService;

    private final List<BorrowingStatus> OPEN_STATUSES = List.of(
        BorrowingStatus.ACTIVE,
        BorrowingStatus.OVERDUE
    );

    @BeforeEach
    void setUp() {
        clock = Clock.fixed(
                Instant.parse("2026-11-23T10:00:00Z"), ZoneId.of("UTC"));
        // Built by hand, not @InjectMocks: the constructor needs the fixed
        // Clock, which no mock can supply.
        transferService = new TransferServiceImpl(
                bookCopyRepository, libraryMemberRepository,
                borrowingRepository, ownershipTransferRepository, clock);
    }

    @Test 
     void giveAway_shouldTransferOwnershipAndRecordTransfer() {
        LibraryMember giver = new LibraryMember("Giver", "giver@test.com", MemberType.INDIVIDUAL);
        giver.setId(1L);
        LibraryMember recipient = new LibraryMember("Recipient", "recipient@test.com", MemberType.INDIVIDUAL);
        recipient.setId(2L);
        BookCopy copy = new BookCopy("BC-1", BookCondition.GOOD,
                LocalDate.of(2026, 11, 23), giver, CopyVisibility.PUBLIC);
        copy.setId(10L);

        when(bookCopyRepository.findById(10L)).thenReturn(Optional.of(copy));
        when(libraryMemberRepository.findById(2L)).thenReturn(Optional.of(recipient));
        when(borrowingRepository.existsByBookCopyIdAndStatusIn(10L,
                List.of(BorrowingStatus.ACTIVE, BorrowingStatus.OVERDUE)))
                .thenReturn(false);
        when(ownershipTransferRepository.save(any(OwnershipTransfer.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        OwnershipTransfer result = transferService.giveAway(new GiveawayRequest(10L, 2L));

        assertThat(copy.getOwner()).isEqualTo(recipient);
        assertThat(copy.getVisibility()).isEqualTo(CopyVisibility.PRIVATE);
        assertThat(copy.isAvailable()).isTrue();
        assertThat(result.getFromMember()).isEqualTo(giver);
        assertThat(result.getToMember()).isEqualTo(recipient);
        assertThat(result.getType()).isEqualTo(TransactionType.GIVEAWAY_DONATION);
        assertThat(result.getTransferDate()).isEqualTo(LocalDate.of(2026, 11, 23));
        assertThat(result.getStatus()).isEqualTo(TransferStatus.TRANSFERRED);
        verify(bookCopyRepository).save(copy);
    }

    @Test 
    void giveAway_shouldThrowWhenCopyNotFound() {
        GiveawayRequest request = new GiveawayRequest(32L, 2L);
        

        when(bookCopyRepository.findById(request.copyId())).thenReturn(Optional.empty());

        assertThrows(BookCopyNotFoundException.class,
            () -> transferService.giveAway(request)
        );

        verify(bookCopyRepository).findById(request.copyId());
        verify(bookCopyRepository, never()).save(any(BookCopy.class));
    }

    @Test 
    void giveAway_shouldThrowWhenRecipientNotFound() {
        GiveawayRequest request = new GiveawayRequest(32L, 2L);

        LibraryMember giver = new LibraryMember("Giver", "giver@test.com", MemberType.INDIVIDUAL);
        giver.setId(1L);

        BookCopy copy = new BookCopy("BC-1", BookCondition.GOOD,
                LocalDate.of(2026, 11, 23), giver, CopyVisibility.PUBLIC);
        copy.setId(10L);

        when(bookCopyRepository.findById(request.copyId())).thenReturn(Optional.of(copy));
        when(libraryMemberRepository.findById(request.recipientMemberId())).thenReturn(Optional.empty());

        assertThrows(MemberNotFoundException.class,
            () -> transferService.giveAway(request)
        );

        verify(bookCopyRepository).findById(request.copyId());
        verify(libraryMemberRepository).findById(request.recipientMemberId());
        verify(bookCopyRepository, never()).save(any(BookCopy.class));
    }

    @Test 
    void giveAway_shouldThrowWhenCopyOnLoan(){
        
        GiveawayRequest request = new GiveawayRequest(32L, 2L);

        LibraryMember giver = new LibraryMember("Giver", "giver@test.com", MemberType.INDIVIDUAL);
        giver.setId(1L);
        LibraryMember recipient = new LibraryMember("Recipient", "recipient@test.com", MemberType.INDIVIDUAL);
        recipient.setId(2L);

        BookCopy copy = new BookCopy("BC-1", BookCondition.GOOD,
                LocalDate.of(2026, 11, 23), giver, CopyVisibility.PUBLIC);
        copy.setId(32L);

        when(bookCopyRepository.findById(request.copyId())).thenReturn(Optional.of(copy));
        when(libraryMemberRepository.findById(request.recipientMemberId())).thenReturn(Optional.of(recipient));
        when(borrowingRepository.existsByBookCopyIdAndStatusIn(copy.getId(), OPEN_STATUSES)).thenReturn(true);

        assertThrows(BookNotAvailableException.class,
                () -> transferService.giveAway(request)
        );
      
        verify(bookCopyRepository, never()).save(any(BookCopy.class));
        verify(ownershipTransferRepository, never()).save(any(OwnershipTransfer.class));
    }

    @Test 
    void giveAway_shouldThrowWhenGivingToYourself(){
         
        GiveawayRequest request = new GiveawayRequest(32L, 1L);

        LibraryMember giver = new LibraryMember("Giver", "giver@test.com", MemberType.INDIVIDUAL);
        giver.setId(1L);

        BookCopy copy = new BookCopy("BC-1", BookCondition.GOOD,
                LocalDate.of(2026, 11, 23), giver, CopyVisibility.PUBLIC);
        copy.setId(32L);

        when(bookCopyRepository.findById(request.copyId())).thenReturn(Optional.of(copy));
        when(libraryMemberRepository.findById(request.recipientMemberId())).thenReturn(Optional.of(giver));

        assertThrows(BookNotAvailableException.class, 
            () -> transferService.giveAway(request)
        );

        verify(bookCopyRepository, never()).save(any(BookCopy.class));
    }

    @Test 
    void giveAway_shouldSucceedForPrivateCopy(){
        GiveawayRequest request = new GiveawayRequest(32L, 2L);

        LibraryMember giver = new LibraryMember("Giver", "giver@test.com", MemberType.INDIVIDUAL);
        giver.setId(1L);
        LibraryMember recipient = new LibraryMember("Recipient", "recipient@test.com", MemberType.INDIVIDUAL);
        recipient.setId(2L);

        BookCopy copy = new BookCopy("BC-1", BookCondition.GOOD,
                LocalDate.of(2026, 11, 23), giver, CopyVisibility.PRIVATE);
        copy.setId(32L);

        when(bookCopyRepository.findById(request.copyId())).thenReturn(Optional.of(copy));
        when(libraryMemberRepository.findById(request.recipientMemberId())).thenReturn(Optional.of(recipient));
        when(borrowingRepository.existsByBookCopyIdAndStatusIn(copy.getId(), OPEN_STATUSES)).thenReturn(false);
        when(ownershipTransferRepository.save(any(OwnershipTransfer.class)))
                .thenAnswer(invocation -> invocation.getArgument(0)
        );

        OwnershipTransfer result = transferService.giveAway(request);

        assertThat(copy.getOwner()).isEqualTo(recipient);
        assertThat(copy.getVisibility()).isEqualTo(CopyVisibility.PRIVATE);
        assertThat(copy.isAvailable()).isTrue();
        assertThat(result.getFromMember()).isEqualTo(giver);
        assertThat(result.getToMember()).isEqualTo(recipient);
        assertThat(result.getType()).isEqualTo(TransactionType.GIVEAWAY_DONATION);
        assertThat(result.getTransferDate()).isEqualTo(LocalDate.of(2026, 11, 23));
        assertThat(result.getStatus()).isEqualTo(TransferStatus.TRANSFERRED);
        verify(bookCopyRepository).save(copy);
    }

    @Test 
    void donateToLibrary_shouldTransferOwnershipToOrganization(){
        LibraryMember giver = new LibraryMember("Giver", "giver@test.com", MemberType.INDIVIDUAL);
        giver.setId(1L);

        LibraryMember library = new LibraryMember("City Library", "library@test.com", MemberType.ORGANIZATION);
        library.setId(2L);

        BookCopy copy = new BookCopy("BC-1", BookCondition.GOOD,
            LocalDate.of(2026, 11, 23), giver, CopyVisibility.PUBLIC);
        copy.setId(10L);

        when(bookCopyRepository.findById(10L)).thenReturn(Optional.of(copy));
        when(libraryMemberRepository.findById(2L)).thenReturn(Optional.of(library));
        when(borrowingRepository.existsByBookCopyIdAndStatusIn(10L, OPEN_STATUSES)).thenReturn(false);
        when(ownershipTransferRepository.save(any(OwnershipTransfer.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        OwnershipTransfer result = transferService.donateToLibrary(new DonateRequest(10L,2L));

         assertThat(copy.getOwner()).isEqualTo(library);
        assertThat(copy.getVisibility()).isEqualTo(CopyVisibility.PRIVATE);
        assertThat(copy.isAvailable()).isTrue();
        assertThat(result.getFromMember()).isEqualTo(giver);
        assertThat(result.getToMember()).isEqualTo(library);
        assertThat(result.getToMember().getType()).isEqualTo(MemberType.ORGANIZATION);
        assertThat(result.getType()).isEqualTo(TransactionType.LIBRARY_DONATION);
        assertThat(result.getTransferDate()).isEqualTo(LocalDate.of(2026, 11, 23));
        assertThat(result.getStatus()).isEqualTo(TransferStatus.TRANSFERRED);
        verify(bookCopyRepository).save(copy);
    }

    @Test 
    void donateToLibrary_shouldThrowWhenRecipientIsNotAnOrganization() {
        LibraryMember giver = new LibraryMember("Giver", "giver@test.com", MemberType.INDIVIDUAL);
        giver.setId(1L);

        LibraryMember recipient = new LibraryMember("City Library", "library@test.com", MemberType.INDIVIDUAL);
        recipient.setId(2L);

        BookCopy copy = new BookCopy("BC-1", BookCondition.GOOD,
            LocalDate.of(2026, 11, 23), giver, CopyVisibility.PUBLIC);
        copy.setId(10L);

        when(bookCopyRepository.findById(10L)).thenReturn(Optional.of(copy));
        when(libraryMemberRepository.findById(2L)).thenReturn(Optional.of(recipient));

        assertThrows(BookNotAvailableException.class,
            () -> transferService.donateToLibrary(new DonateRequest(10L, 2L))
        );

        verify(bookCopyRepository, never()).save(any(BookCopy.class));
        verify(ownershipTransferRepository, never()).save(any(OwnershipTransfer.class));
    }
}
