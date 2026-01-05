package com.heroku.java.repository;

import com.heroku.java.model.Bottomwear;
import com.heroku.java.model.Product;
import com.heroku.java.model.Topwear;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.List;

@Repository
public interface ProductRepository extends JpaRepository<Product, Long> {

    @Query(nativeQuery = true, value = """
    SELECT p.id, p.name, p.size, p.price, p.description, 
           p.stock, p.image, p.type, p.category, p.created_at, 
           p.updated_at, COALESCE(stocked.total_variants, 0) as total_variants
    FROM products p
    LEFT JOIN (
        SELECT name, COUNT(*) AS total_variants
        FROM products
        WHERE stock > 0
        GROUP BY name
    ) stocked ON p.name = stocked.name
    WHERE p.id IN (
        SELECT MIN(id)
        FROM products
        GROUP BY name
    )
    AND p.stock > 0
    """)
    List<Object[]> findProductCatalogueRaw();

    // Add to ProductRepository.java
    @Query("SELECT CASE WHEN COUNT(oi) > 0 THEN true ELSE false END FROM OrderItem oi WHERE oi.product.id = :productId")
    boolean isProductReferencedInOrders(@Param("productId") Long productId);

    // Method to convert raw result to Product objects
    default List<Product> findProductCatalogue() {
        List<Object[]> rawResults = findProductCatalogueRaw();
        List<Product> products = new ArrayList<>();

        for (Object[] row : rawResults) {
            Product product = new Product();
            product.setId(((Number) row[0]).longValue());
            product.setName((String) row[1]);
            product.setSize((String) row[2]);
            product.setPrice((Double) row[3]);
            product.setDescription((String) row[4]);
            product.setStock((Integer) row[5]);
            product.setImage((String) row[6]);
            product.setType((String) row[7]);
            product.setCategory((String) row[8]);
            // Handle dates if needed
            // product.setCreatedAt((Timestamp) row[9]);
            // product.setUpdatedAt((Timestamp) row[10]);

            // Set the variant count
            product.setVariantCount(((Number) row[11]).intValue());

            products.add(product);
        }

        return products;
    }

    List<Product> findByNameContainingIgnoreCase(String name);

    List<Product> findByType(String type);

    List<Product> findByCategory(String category);

    List<Product> findByPriceLessThanEqual(double price);

    @Query("SELECT DISTINCT p.name FROM Product p")
    List<String> findDistinctProductNames();

    @Query("SELECT COUNT(p) FROM Product p WHERE p.name = ?1 AND p.size <> ?2")
    int countVariantsByNameAndNotSize(String name, String size);

    // For Topwear specific queries
    List<Topwear> findTopwearByCollarType(String collarType);

    // For Bottomwear specific queries
    List<Bottomwear> findBottomwearByFitType(String fitType);


}
