package com.bookstore.catalogue.repository;

import com.bookstore.catalogue.entity.Book;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

/**
 * Persistence operations for catalogue books, including inventory locking.
 */
public interface BookRepository extends JpaRepository<Book, Long> {

    /**
     * Loads a book while acquiring a write lock for its inventory row.
     *
     * @param bookId identifier of the book to lock
     * @return the locked book, or an empty result if it does not exist
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT b FROM Book b WHERE b.id = :bookId")
    Optional<Book> findByIdForUpdate(
            @Param("bookId") Long bookId);
}