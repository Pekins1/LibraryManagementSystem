package com.prahkel.library.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.prahkel.library.model.OwnershipTransfer;

public interface OwnershipTransferRepository extends JpaRepository<OwnershipTransfer, Long>{
    
}
