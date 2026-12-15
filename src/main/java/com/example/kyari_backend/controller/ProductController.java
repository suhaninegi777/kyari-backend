package com.example.kyari_backend.controller;

import com.example.kyari_backend.entity.Product;
import com.example.kyari_backend.repository.ProductRepository;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/products")
public class ProductController {
    private final ProductRepository productRepo;

    public ProductController(ProductRepository productRepo) {
        this.productRepo = productRepo;
    }

    @GetMapping
    public List<Product> list(@RequestParam(required = false) String category) {
        if (category != null && !category.equalsIgnoreCase("All")) {
            return productRepo.findByCategoryAndAvailableTrue(category);
        }
        return productRepo.findByAvailableTrue();
    }
}