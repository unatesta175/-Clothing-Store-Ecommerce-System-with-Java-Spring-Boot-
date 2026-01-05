package com.heroku.java.repository;

import com.heroku.java.model.Payment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface PaymentRepository extends JpaRepository<Payment, Integer> {

    /**
     * Find payment by billcode (ToyyibPay specific)
     */
    Optional<Payment> findByBillcode(String billcode);

    /**
     * Find payment by transaction number
     */
    Optional<Payment> findByTransactionNo(String transactionNo);

    /**
     * Find payment by order ID
     */
    Payment findByOrder_Id(int orderId);

    /**
     * Count payments by status
     */
    long countByStatus(String status);

    /**
     * Find payments by method (e.g., "ToyyibPay")
     */
    java.util.List<Payment> findByMethod(String method);

    /**
     * Find payments by status
     */
    java.util.List<Payment> findByStatus(String status);

    /**
     * Find payments with amount greater than specified value
     */
    java.util.List<Payment> findByAmountGreaterThan(double amount);

    /**
     * Find payments with amount less than specified value
     */
    java.util.List<Payment> findByAmountLessThan(double amount);

    /**
     * Check if payment exists for an order
     */
    boolean existsByOrder_Id(int orderId);
}