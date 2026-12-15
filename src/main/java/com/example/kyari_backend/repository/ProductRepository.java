package com.example.kyari_backend.repository;


import com.example.kyari_backend.entity.Product;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import java.util.List;

public interface ProductRepository extends JpaRepository<Product, Long> {
    List<Product> findByAvailableTrue();
    List<Product> findByCategoryAndAvailableTrue(String category);

    @Query("SELECT p FROM Product p WHERE p.stockQty <= p.lowStockThreshold ORDER BY p.stockQty ASC")
    List<Product> findLowStockProducts();

    // Ek saath do log kharidein toh bhi stock minus mein nahi jayega
    @Modifying
    @Query("UPDATE Product p SET p.stockQty = p.stockQty - :qty " +
            "WHERE p.id = :id AND p.available = true AND p.stockQty >= :qty")
    int deductStock(@Param("id") Long id, @Param("qty") int qty);

    // Order cancel hone par stock wapas add karne ke liye
    @Modifying
    @Query("UPDATE Product p SET p.stockQty = p.stockQty + :qty WHERE p.id = :id")
    int restoreStock(@Param("id") Long id, @Param("qty") int qty);
}