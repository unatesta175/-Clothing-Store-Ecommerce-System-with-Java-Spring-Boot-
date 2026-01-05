package com.heroku.java.repository;

import com.heroku.java.model.Cart;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface CartRepository extends JpaRepository<Cart, Integer> {
    // Using property expressions with the new entity relationships
    Optional<Cart> findByCustomer_Id(Long customerId);

    // For backward compatibility with existing code
    default Optional<Cart> findByCustomerId(Long customerId) {
        return findByCustomer_Id(customerId);
    }
}