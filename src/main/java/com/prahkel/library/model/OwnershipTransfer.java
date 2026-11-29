package com.prahkel.library.model;

import jakarta.persistence.*;
import java.time.LocalDate;


@Entity 
@Table(name = "ownership_transfers")
public class OwnershipTransfer {
    @Id 
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "book_copy_id", nullable = false)
    private BookCopy bookCopy;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "from_member_id", nullable = false)
    private LibraryMember fromMember;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "to_member_id", nullable = false)
    private LibraryMember toMember;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TransactionType type;

    @Column(name = "transfer_date", nullable = false)
    private LocalDate transferDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TransferStatus status;

    protected OwnershipTransfer() {
        // Required by JPA.
    }

    public OwnershipTransfer(BookCopy bookCopy,
                             LibraryMember fromMember,
                             LibraryMember toMember,
                             TransactionType type,
                             LocalDate transferDate) {
        this.bookCopy = bookCopy;
        this.fromMember = fromMember;
        this.toMember = toMember;
        this.type = type;
        this.transferDate = transferDate;
        this.status = TransferStatus.TRANSFERRED;
    }

    // Getters and setters for every field (id, bookCopy, fromMember,
    // toMember, type, transferDate, status) — same style as Borrowing.

    public Long getId(){
        return id;
    }

    public void setId(Long id){
        this.id = id;
    }

    public BookCopy getBookCopy(){
        return bookCopy;
    }

    public void setBookCopy(BookCopy bookCopy){
        this.bookCopy = bookCopy;
    }

    public LibraryMember getFromMember(){
        return fromMember;
    }

    public void setFromMember(LibraryMember fromMember){
        this.fromMember = fromMember;
    }

    public LibraryMember getToMember(){
        return toMember;
    }

    public void setToMember(LibraryMember toMember){
        this.toMember = toMember;
    }

    public TransactionType getType(){
        return type;
    }

    public void setType(TransactionType type){
        this.type = type;
    }

    public LocalDate getTransferDate(){
        return transferDate;
    }

    public void setTransferDate(LocalDate transferDate){
        this.transferDate = transferDate;
    }

    public TransferStatus getStatus(){
        return status;
    }

    public void setStatus(TransferStatus status){
        this.status = status;
    }
}
    

