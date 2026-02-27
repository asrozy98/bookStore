package com.faisal.bookStore.service;

import com.faisal.bookStore.dto.request.BookRequest;
import com.faisal.bookStore.dto.request.UpdateBookRequest;
import com.faisal.bookStore.dto.response.BookResponse;
import com.faisal.bookStore.dto.response.PageResponse;
import com.faisal.bookStore.entity.Book;
import com.faisal.bookStore.exception.ResourceNotFoundException;
import com.faisal.bookStore.repository.BookRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class BookService {

    private final BookRepository bookRepository;

    public PageResponse<BookResponse> getBooks(String query, String sort, int page, int limit) {
        Sort sorting = parseSort(sort);
        Pageable pageable = PageRequest.of(page - 1, limit, sorting);

        // jika tidak gunakan findAll() — hindari null parameter di JPQL PostgreSQL
        Page<Book> bookPage;
        if (StringUtils.hasText(query)) {
            bookPage = bookRepository.searchByKeyword(query, pageable);
        } else {
            bookPage = bookRepository.findAll(pageable);
        }

        List<BookResponse> items = bookPage.getContent().stream()
                .map(this::mapToBookResponse)
                .toList();

        return PageResponse.<BookResponse>builder()
                .items(items)
                .page(page)
                .total(bookPage.getTotalElements())
                .build();
    }

    public BookResponse getBookById(UUID id) {
        return mapToBookResponse(findBookById(id));
    }

    @Transactional
    public BookResponse createBook(BookRequest request) {
        Book book = Book.builder()
                .title(request.getTitle())
                .author(request.getAuthor())
                .price(request.getPrice())
                .stock(request.getStock())
                .build();
        return mapToBookResponse(bookRepository.save(book));
    }

    @Transactional
    public BookResponse updateBook(UUID id, UpdateBookRequest request) {
        Book book = findBookById(id);

        if (StringUtils.hasText(request.getTitle())) {
            book.setTitle(request.getTitle());
        }
        if (StringUtils.hasText(request.getAuthor())) {
            book.setAuthor(request.getAuthor());
        }
        if (request.getPrice() != null) {
            book.setPrice(request.getPrice());
        }
        if (request.getStock() != null) {
            book.setStock(request.getStock());
        }

        return mapToBookResponse(bookRepository.save(book));
    }

    @Transactional
    public void deleteBook(UUID id) {
        Book book = findBookById(id);
        bookRepository.delete(book);
    }

    public Book findBookById(UUID id) {
        return bookRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Book", "id", id));
    }

    public BookResponse mapToBookResponse(Book book) {
        return BookResponse.builder()
                .id(book.getId())
                .title(book.getTitle())
                .author(book.getAuthor())
                .price(book.getPrice())
                .stock(book.getStock())
                .build();
    }

    private Sort parseSort(String sort) {
        if (!StringUtils.hasText(sort)) {
            return Sort.by(Sort.Direction.DESC, "createdAt");
        }
        String[] parts = sort.split(":");
        String field = parts[0];
        Sort.Direction direction = (parts.length > 1 && "desc".equalsIgnoreCase(parts[1]))
                ? Sort.Direction.DESC
                : Sort.Direction.ASC;

        // Validasi field yang boleh di-sort
        if (!List.of("title", "author", "price", "stock", "createdAt").contains(field)) {
            field = "createdAt";
            direction = Sort.Direction.DESC;
        }
        return Sort.by(direction, field);
    }
}
