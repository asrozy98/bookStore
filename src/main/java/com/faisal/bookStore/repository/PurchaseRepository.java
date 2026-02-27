package com.faisal.bookStore.repository;

import com.faisal.bookStore.entity.Purchase;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface PurchaseRepository extends JpaRepository<Purchase, UUID> {
    List<Purchase> findByUserIdOrderByCreatedAtDesc(UUID userId);
}
