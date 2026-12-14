package com.foodslot.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.foodslot.entity.Customer;

import jakarta.persistence.LockModeType;

public interface CustomerRepository extends JpaRepository<Customer, Integer> {

    Optional<Customer> findByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCase(String email);

    /** Row lock: serialises concurrent orders of the same customer (order rate limiting). */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from Customer c where c.id = :id")
    Optional<Customer> findByIdForUpdate(@Param("id") Integer id);

    List<Customer> findAllByOrderByCreatedAtDesc();

    /** q must already have LIKE wildcards escaped with '!' */
    @Query("select c from Customer c where lower(c.fullName) like lower(concat('%', :q, '%')) escape '!' "
            + "or lower(c.email) like lower(concat('%', :q, '%')) escape '!' order by c.createdAt desc")
    List<Customer> search(@Param("q") String q);
}
