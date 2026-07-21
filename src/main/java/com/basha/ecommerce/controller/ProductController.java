package com.basha.ecommerce.controller;


import com.basha.ecommerce.dto.ProductRequest;
import com.basha.ecommerce.dto.ProductResponse;
import com.basha.ecommerce.entity.Product;
import com.basha.ecommerce.service.ProductService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
@Tag(
        name = "Product Management",
        description = "Product CRUD APIs"
)
public class ProductController {

    private final ProductService productService;
    public ProductController(ProductService productService) {
        this.productService = productService;
    }

    @PostMapping("/products")
    @Operation(
            summary = "Create product",
            description = "Creates a new product. Admin access required."
    )
    public ResponseEntity<ProductResponse> createProduct(@Valid @RequestBody ProductRequest productRequest) {
        return ResponseEntity.ok(productService.createProduct(productRequest));

    }
    @Operation(
            summary = "Get product by ID",
            description = "Returns product details."
    )
    @GetMapping("/products/{id}")
    public ResponseEntity<ProductResponse> getProduct(@PathVariable Long id) {
        return ResponseEntity.ok(productService.getProductById(id));
    }
    @Operation(
            summary = "Get all products",
            description = "Returns paginated list of products."
    )
    @GetMapping("/products")
    public ResponseEntity<Page<ProductResponse>> getAllProducts(@RequestParam(defaultValue = "0") int page,
                                                                @RequestParam(defaultValue = "10") int size,
                                                                @RequestParam(defaultValue = "id") String sortBy,
                                                                @RequestParam(defaultValue = "asc") String sortDir) {
        return ResponseEntity.ok(productService.getAllProducts(page,size,sortBy,sortDir));
    }
    @Operation(
            summary = "Update product",
            description = "Updates product details. Admin access required."
    )
    @PutMapping("/products/{id}")
    public ResponseEntity<ProductResponse> updateProduct(@PathVariable Long id, @Valid @RequestBody ProductRequest productRequest) {
        return ResponseEntity.ok(productService.updateProduct(id, productRequest));
    }
    @Operation(
            summary = "Delete product",
            description = "Deletes a product. Admin access required."
    )
    @DeleteMapping("/products/{id}")
    public ResponseEntity<?> deleteProduct(@PathVariable Long id) {
        productService.deleteProduct(id);
        return ResponseEntity.noContent().build();

    }
}
