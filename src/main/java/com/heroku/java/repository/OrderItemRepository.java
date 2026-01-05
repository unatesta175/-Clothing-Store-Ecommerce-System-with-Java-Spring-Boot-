package com.heroku.java.repository;

import com.heroku.java.model.OrderItem;
import com.heroku.java.model.OrderItemPK;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface OrderItemRepository extends JpaRepository<OrderItem, OrderItemPK> {

    // Find all items for a specific order
    List<OrderItem> findByOrder_Id(int orderId);

    // Find an order item by order ID and product ID
    Optional<OrderItem> findByOrder_IdAndProduct_Id(int orderId, Long productId);

    // Count the number of items in an order
    long countByOrder_Id(int orderId);

    // Sum the quantity of a specific product across all orders
    @Query("SELECT SUM(oi.quantity) FROM OrderItem oi WHERE oi.product.id = :productId")
    Long getTotalProductQuantitySold(@Param("productId") Long productId);

    // Calculate the total price of items in an order
    @Query("SELECT SUM(oi.price * oi.quantity) FROM OrderItem oi WHERE oi.order.id = :orderId")
    Double calculateOrderTotal(@Param("orderId") int orderId);

    // Find most popular products (by quantity sold)
    @Query("SELECT oi.product.id, SUM(oi.quantity) as total FROM OrderItem oi GROUP BY oi.product.id ORDER BY total DESC")
    List<Object[]> findMostPopularProducts();

    // Find order items with a quantity greater than the specified amount
    List<OrderItem> findByQuantityGreaterThan(int quantity);

    // Find order items for a specific product
    List<OrderItem> findByProduct_Id(Long productId);

    // Find order items by price range
    List<OrderItem> findByPriceBetween(double minPrice, double maxPrice);
}