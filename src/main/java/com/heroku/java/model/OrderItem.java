package com.heroku.java.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;

import java.io.Serializable;

@Entity
@Table(name = "order_items")
@Data
@NoArgsConstructor
/*@AllArgsConstructor*/
@IdClass(OrderItemPK.class)
public class OrderItem implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "order_id", nullable = false)
    @ToString.Exclude
    private Order order;

    @Id
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_id", nullable = false)
    @ToString.Exclude
    private Product product;

    @Column(nullable = false)
    private int quantity;

    @Column(nullable = false)
    private double price;

    // Constructor with order and product
    public OrderItem(Order order, Product product, int quantity, double price) {
        this.order = order;
        this.product = product;
        this.quantity = quantity;
        this.price = price;
    }

    // Convenience methods to maintain compatibility with existing code
    public int getOrderId() {
        return order != null ? order.getId() : 0;
    }

    public void setOrderId(int orderId) {
        if (this.order == null) {
            this.order = new Order();
        }
        this.order.setId(orderId);
    }

    public Long getProductId() {
        return product != null ? product.getId() : null;
    }

    public void setProductId(int productId) {
        if (this.product == null) {
            this.product = new Product();
        }
        this.product.setId((long) productId);
    }

    // Calculate subtotal for this item
    public double getSubtotal() {
        return price * quantity;
    }
}