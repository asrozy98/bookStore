package com.faisal.bookStore.service;

import com.faisal.bookStore.dto.request.PurchaseRequest;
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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PurchaseServiceTest {

    @Mock
    private PurchaseRepository purchaseRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private BookService bookService;
    @Mock
    private EntityManager entityManager;

    @InjectMocks
    private PurchaseService purchaseService;

    private User sampleUser;
    private Book sampleBook;

    @BeforeEach
    void setUp() {
        sampleUser = User.builder()
                .id(UUID.randomUUID())
                .email("user@example.com")
                .name("Test User")
                .createdAt(LocalDateTime.now())
                .build();

        sampleBook = Book.builder()
                .id(UUID.randomUUID())
                .title("Test Code")
                .author("Isall")
                .price(new BigDecimal("10.000"))
                .stock(10)
                .createdAt(LocalDateTime.now())
                .build();
    }

    @Test
    void createPurchaseSucceedIfStockIsSufficient() {
        PurchaseRequest request = new PurchaseRequest();
        request.setBookId(sampleBook.getId());
        request.setQuantity(2);

        Purchase savedPurchase = Purchase.builder()
                .id(UUID.randomUUID())
                .user(sampleUser)
                .book(sampleBook)
                .quantity(2)
                .unitPrice(sampleBook.getPrice())
                .totalPrice(sampleBook.getPrice().multiply(BigDecimal.valueOf(2)))
                .createdAt(LocalDateTime.now())
                .build();

        when(userRepository.findByEmail("user@example.com")).thenReturn(Optional.of(sampleUser));
        when(entityManager.find(Book.class, sampleBook.getId(), LockModeType.PESSIMISTIC_WRITE))
                .thenReturn(sampleBook);
        when(entityManager.merge(any(Book.class))).thenReturn(sampleBook);
        when(purchaseRepository.save(any(Purchase.class))).thenReturn(savedPurchase);
        when(bookService.mapToBookResponse(any(Book.class))).thenCallRealMethod();

        PurchaseResponse response = purchaseService.createPurchase(request, "user@example.com");

        assertThat(response).isNotNull();
        assertThat(response.getQuantity()).isEqualTo(2);
        assertThat(response.getTotalPrice()).isEqualByComparingTo("20.000");
    }

    @Test
    void createPurchaseThrowIfStockInsufficient() {
        PurchaseRequest request = new PurchaseRequest();
        request.setBookId(sampleBook.getId());
        request.setQuantity(20); // lebih dari stock 10

        when(userRepository.findByEmail("user@example.com")).thenReturn(Optional.of(sampleUser));
        when(entityManager.find(Book.class, sampleBook.getId(), LockModeType.PESSIMISTIC_WRITE))
                .thenReturn(sampleBook);

        assertThatThrownBy(() -> purchaseService.createPurchase(request, "user@example.com"))
                .isInstanceOf(InsufficientStockException.class);

        verify(purchaseRepository, never()).save(any());
    }

    @Test
    void createPurchaseThrowIfBookNotFound() {
        PurchaseRequest request = new PurchaseRequest();
        UUID randomBookId = UUID.randomUUID();
        request.setBookId(randomBookId);
        request.setQuantity(1);

        when(userRepository.findByEmail("user@example.com")).thenReturn(Optional.of(sampleUser));
        when(entityManager.find(Book.class, randomBookId, LockModeType.PESSIMISTIC_WRITE)).thenReturn(null);

        assertThatThrownBy(() -> purchaseService.createPurchase(request, "user@example.com"))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void getMyPurchasesReturnOnlyUserPurchases() {
        Purchase purchase = Purchase.builder()
                .id(UUID.randomUUID())
                .user(sampleUser)
                .book(sampleBook)
                .quantity(1)
                .unitPrice(sampleBook.getPrice())
                .totalPrice(sampleBook.getPrice())
                .createdAt(LocalDateTime.now())
                .build();

        when(userRepository.findByEmail("user@example.com")).thenReturn(Optional.of(sampleUser));
        when(purchaseRepository.findByUserIdOrderByCreatedAtDesc(sampleUser.getId()))
                .thenReturn(List.of(purchase));
        when(bookService.mapToBookResponse(any(Book.class))).thenCallRealMethod();

        List<PurchaseResponse> result = purchaseService.getMyPurchases("user@example.com");

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getUserId()).isEqualTo(sampleUser.getId());
    }
}
