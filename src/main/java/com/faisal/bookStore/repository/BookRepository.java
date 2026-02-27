package com.faisal.bookStore.repository;

import com.faisal.bookStore.entity.Book;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.UUID;

public interface BookRepository extends JpaRepository<Book, UUID> {

    // Hanya dipanggil ketika query tidak null/kosong — tanpa null-check di JPQL
    // agar PostgreSQL tidak bingung menentukan tipe parameter null
    @Query("SELECT b FROM Book b WHERE " +
           "LOWER(b.title) LIKE LOWER(CONCAT('%', :query, '%')) " +
           "OR LOWER(b.author) LIKE LOWER(CONCAT('%', :query, '%'))")
    Page<Book> searchByKeyword(@Param("query") String query, Pageable pageable);
}
