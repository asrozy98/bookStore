package com.faisal.bookStore.service;

import com.faisal.bookStore.dto.request.BookRequest;
import com.faisal.bookStore.dto.request.UpdateBookRequest;
import com.faisal.bookStore.dto.response.BookResponse;
import com.faisal.bookStore.dto.response.PageResponse;
import com.faisal.bookStore.entity.Book;
import com.faisal.bookStore.exception.ResourceNotFoundException;
import com.faisal.bookStore.repository.BookRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BookServiceTest {

    @Mock
    private BookRepository bookRepository;

    @InjectMocks
    private BookService bookService;

    private Book sampleBook;

    @BeforeEach
    void setUp() {
        sampleBook = Book.builder()
                .id(UUID.randomUUID())
                .title("Test Code")
                .author("Isall")
                .price(new BigDecimal("10.000"))
                .stock(100)
                .createdAt(LocalDateTime.now())
                .build();
    }

    @Test
    void getBooksReturnPaginatedResult() {
        Page<Book> page = new PageImpl<>(List.of(sampleBook));
        when(bookRepository.findAll(any(Pageable.class))).thenReturn(page);

        PageResponse<BookResponse> result = bookService.getBooks(null, null, 1, 10);

        assertThat(result.getItems()).hasSize(1);
        assertThat(result.getTotal()).isEqualTo(1);
        assertThat(result.getPage()).isEqualTo(1);
        assertThat(result.getItems().get(0).getTitle()).isEqualTo("Test Code");
    }

    @Test
    void createBookReturnBookResponse() {
        BookRequest request = new BookRequest();
        request.setTitle("Test Code");
        request.setAuthor("Isall");
        request.setPrice(new BigDecimal("10.000"));
        request.setStock(100);

        when(bookRepository.save(any(Book.class))).thenReturn(sampleBook);

        BookResponse response = bookService.createBook(request);

        assertThat(response.getTitle()).isEqualTo("Test Code");
        assertThat(response.getAuthor()).isEqualTo("Isall");
    }

    @Test
    void getBookByIdThrowExceptionIfNotFound() {
        UUID randomId = UUID.randomUUID();
        when(bookRepository.findById(randomId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> bookService.getBookById(randomId))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void updateBookUpdateFieldsPartially() {
        UUID bookId = sampleBook.getId();
        UpdateBookRequest request = new UpdateBookRequest();
        request.setPrice(new BigDecimal("15.000"));

        Book updatedBook = Book.builder()
                .id(bookId)
                .title("Test Code")
                .author("Isall")
                .price(new BigDecimal("15.000"))
                .stock(100)
                .createdAt(sampleBook.getCreatedAt())
                .build();

        when(bookRepository.findById(bookId)).thenReturn(Optional.of(sampleBook));
        when(bookRepository.save(any(Book.class))).thenReturn(updatedBook);

        BookResponse response = bookService.updateBook(bookId, request);

        assertThat(response.getPrice()).isEqualByComparingTo("15.000");
    }

    @Test
    void deleteBookDeleteSuccessfully() {
        UUID bookId = sampleBook.getId();
        when(bookRepository.findById(bookId)).thenReturn(Optional.of(sampleBook));
        doNothing().when(bookRepository).delete(sampleBook);

        assertThatCode(() -> bookService.deleteBook(bookId)).doesNotThrowAnyException();
        verify(bookRepository).delete(sampleBook);
    }
}
