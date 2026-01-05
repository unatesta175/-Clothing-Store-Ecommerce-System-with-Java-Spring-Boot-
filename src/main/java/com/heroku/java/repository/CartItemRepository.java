package com.heroku.java.repository;

import com.heroku.java.model.CartItem;
import com.heroku.java.model.CartItemPK;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Repository
public interface CartItemRepository extends JpaRepository<CartItem, CartItemPK> {
    // Methods using JPA property expressions with the new composite key
    List<CartItem> findByCart_Id(int cartId);
    Optional<CartItem> findByCart_IdAndProduct_Id(int cartId, Long productId);

    @Modifying
    @Transactional
    void deleteByCart_IdAndProduct_Id(int cartId, Long productId);

    @Modifying
    @Transactional
    void deleteByCart_Id(int cartId);

    @Query("SELECT COUNT(ci) FROM CartItem ci WHERE ci.cart.id = :cartId")
    int countByCart_Id(@Param("cartId") int cartId);

    // For backward compatibility with existing code
    default List<CartItem> findByCartId(int cartId) {
        return findByCart_Id(cartId);
    }

    default Optional<CartItem> findByCartIdAndProductId(int cartId, int productId) {
        return findByCart_IdAndProduct_Id(cartId, Long.valueOf(productId));
    }

    @Transactional
    default void deleteByCartIdAndProductId(int cartId, int productId) {
        deleteByCart_IdAndProduct_Id(cartId, Long.valueOf(productId));
    }

    @Transactional
    default void deleteByCartId(int cartId) {
        deleteByCart_Id(cartId);
    }

    default int countByCartId(int cartId) {
        return countByCart_Id(cartId);
    }
}