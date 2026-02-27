package com.faisal.bookStore.service;

import com.faisal.bookStore.dto.request.PurchaseRequest;
import com.faisal.bookStore.dto.response.BookResponse;
import com.faisal.bookStore.dto.response.PurchaseResponse;
import com.faisal.bookStore.entity.Book;
import com.faisal.bookStore.entity.Purchase;
import com.faisal.bookStore.entity.User;
import com.faisal.bookStore.exception.InsufficientStockException;
import com.faisal.bookStore.exception.ResourceNotFoundException;
import com.faisal.bookStore.repository.PurchaseRepository;
import com.faisal.bookStore.repository.UserRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
@RequiredArgsConstructor
public class PurchaseService {

    private final PurchaseRepository purchaseRepository;
    private final UserRepository userRepository;
    private final BookService bookService;
    private final EntityManager entityManager;

    @Transactional
    public PurchaseResponse createPurchase(PurchaseRequest request, String userEmail) {
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User", "email", userEmail));

        // Pessimistic lock untuk cegah race condition stok
        Book book = entityManager.find(Book.class, request.getBookId(), LockModeType.PESSIMISTIC_WRITE);
        if (book == null) {
            throw new ResourceNotFoundException("Book", "id", request.getBookId());
        }

        // Cek stok
        if (book.getStock() < request.getQuantity()) {
            throw new InsufficientStockException(
                String.format("Insufficient stock. Requested: %d, Available: %d",
                    request.getQuantity(), book.getStock())
            );
        }

        // Kurangi stok
        book.setStock(book.getStock() - request.getQuantity());
        entityManager.merge(book);

        // Hitung harga (snapshot pada saat transaksi)
        BigDecimal unitPrice = book.getPrice();
        BigDecimal totalPrice = unitPrice.multiply(BigDecimal.valueOf(request.getQuantity()));

        Purchase purchase = Purchase.builder()
                .user(user)
                .book(book)
                .quantity(request.getQuantity())
                .unitPrice(unitPrice)
                .totalPrice(totalPrice)
                .build();

        Purchase saved = purchaseRepository.save(purchase);
        return mapToPurchaseResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<PurchaseResponse> getMyPurchases(String userEmail) {
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User", "email", userEmail));

        return purchaseRepository.findByUserIdOrderByCreatedAtDesc(user.getId())
                .stream()
                .map(this::mapToPurchaseResponse)
                .toList();
    }

    private PurchaseResponse mapToPurchaseResponse(Purchase purchase) {
        BookResponse bookResponse = bookService.mapToBookResponse(purchase.getBook());
        return PurchaseResponse.builder()
                .id(purchase.getId())
                .userId(purchase.getUser().getId())
                .bookId(purchase.getBook().getId())
                .quantity(purchase.getQuantity())
                .unitPrice(purchase.getUnitPrice())
                .totalPrice(purchase.getTotalPrice())
                .createdAt(purchase.getCreatedAt())
                .book(bookResponse)
                .build();
    }
}
