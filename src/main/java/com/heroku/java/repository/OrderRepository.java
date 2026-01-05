package com.heroku.java.repository;

import com.heroku.java.model.Order;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface OrderRepository extends JpaRepository<Order, Integer> {

    // Find orders by customer ID, ordered by created date descending (newest first)
    List<Order> findByCustomer_IdOrderByCreatedAtDesc(Long customerId);

    // Find all orders ordered by created date descending (newest first)
    List<Order> findAllByOrderByCreatedAtDesc();

    // Find orders by status
    List<Order> findByStatus(String status);

    // Count orders by customer ID
    long countByCustomer_Id(Long customerId);

    // Count orders by status
    long countByStatus(String status);

    // Check if an order exists for a specific customer
    boolean existsByCustomer_Id(Long customerId);

    // Find orders created between two dates
    // List<Order> findByCreatedAtBetween(LocalDateTime startDate, LocalDateTime endDate);

    // Find orders with a specific payment method
    List<Order> findByPayment_Method(String paymentMethod);

    // Find orders with a total price greater than the specified amount
    List<Order> findByTotalPriceGreaterThan(double amount);

    // Find orders with a total price less than the specified amount
    List<Order> findByTotalPriceLessThan(double amount);

    // Find orders that contain a specific product (via order items)
    List<Order> findByOrderItems_Product_Id(Long productId);

    // Find orders by customer ID with completed payments
    List<Order> findByCustomer_IdAndPayment_StatusOrderByCreatedAtDesc(Long customerId, String paymentStatus);

    List<Order> findByStatusNot(String failed);

    // Add this method to OrderRepository
    List<Order> findByPayment_Status(String status);
}