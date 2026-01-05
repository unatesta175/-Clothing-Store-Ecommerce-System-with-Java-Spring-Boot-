package com.heroku.java.model;

import jakarta.persistence.*;
import lombok.*;

import java.io.Serializable;

@Entity
@Table(name = "cart_items",
        uniqueConstraints = @UniqueConstraint(columnNames = {"cart_id", "product_id"}))
@Data
@NoArgsConstructor
@AllArgsConstructor
@IdClass(CartItemPK.class)
public class CartItem implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "cart_id", nullable = false)
    @ToString.Exclude
    private Cart cart;

    @Id
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_id", nullable = false)
    @ToString.Exclude
    private Product product;

    @Column(nullable = false)
    private int quantity;

    @Column(nullable = false)
    private double price;

    // Constructor with cart and product
    public CartItem(Cart cart, Product product, int quantity) {
        this.cart = cart;
        this.product = product;
        this.quantity = quantity;
        this.price = product.getPrice();
    }

    // Convenience methods to maintain compatibility with existing code
    public int getCartId() {
        return cart != null ? cart.getId() : 0;
    }

    public void setCartId(int cartId) {
        if (this.cart == null) {
            this.cart = new Cart();
        }
        this.cart.setId(cartId);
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

    // Helper method to update quantity
    public void addQuantity(int quantity) {
        this.quantity += quantity;
    }

    // Calculate subtotal for this item
    public double getSubtotal() {
        return price * quantity;
    }
}