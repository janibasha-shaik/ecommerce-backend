package com.basha.ecommerce.service;


import com.basha.ecommerce.dto.ProductRequest;
import com.basha.ecommerce.dto.ProductResponse;
import com.basha.ecommerce.entity.Product;
import com.basha.ecommerce.exception.ProductNotFoundException;
import com.basha.ecommerce.repository.ProductRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;

import java.util.Set;


@Service
@Slf4j
public class ProductService {

    private final ProductRepository productRepository;
    public ProductService(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    @PreAuthorize("hasRole('ADMIN')")
    public ProductResponse createProduct(ProductRequest productRequest) {

        Product product = new Product();
        product.setName(productRequest.getName());
        product.setDescription(productRequest.getDescription());
        product.setPrice(productRequest.getPrice());
        product.setCategory(productRequest.getCategory());
        product.setStockQuantity(productRequest.getStockQuantity());
       Product savedProduct =  productRepository.save(product);
        log.info("Product created successfully Id={},Name={}",savedProduct.getId(),savedProduct.getName());
       return convertToResponse(savedProduct);


    }
    @PreAuthorize("hasAnyRole('ADMIN','USER')")
    public ProductResponse getProductById(Long id) {
        Product product = getProductOrThrow(id);
    return convertToResponse(product);
    }
    @PreAuthorize("hasAnyRole('ADMIN','USER')")
    public Page<ProductResponse> getAllProducts(int page, int size, String sortBy, String sortDir) {
        if(!ALLOWED_SORT_FIELDS.contains(sortBy)) {
            sortBy="id";
        }
        Sort sort = sortDir.equalsIgnoreCase("asc") ? Sort.by(sortBy).ascending() : Sort.by(sortBy).descending();
        Pageable pageable = PageRequest.of(page, size,sort);
       Page<Product> products = productRepository.findAll(pageable);
        Page<ProductResponse> response = products
                .map(product -> convertToResponse(product));

        return response;

    }
    @PreAuthorize("hasRole('ADMIN')")
    public ProductResponse updateProduct(Long id,ProductRequest productRequest) {
        Product existingProduct = getProductOrThrow(id);
        existingProduct.setName(productRequest.getName());
        existingProduct.setDescription(productRequest.getDescription());
        existingProduct.setPrice(productRequest.getPrice());
        existingProduct.setCategory(productRequest.getCategory());
        existingProduct.setStockQuantity(productRequest.getStockQuantity());
        Product updatedProduct = productRepository.save(existingProduct);
        log.info("Product updated successfully Id={},Name={}",id,updatedProduct.getName());
        return convertToResponse(updatedProduct);

    }

    @PreAuthorize("hasRole('ADMIN')")
    public void deleteProduct(Long id) {
        Product product = getProductOrThrow(id);
        productRepository.delete(product);
        log.info("Product deleted successfully Id={},Name={}",id,product.getName());
    }
    private ProductResponse convertToResponse(Product product) {
        return ProductResponse.builder()
                .id(product.getId())
                .name(product.getName())
                .description(product.getDescription())
                .price(product.getPrice())
                .category(product.getCategory())
                .stockQuantity(product.getStockQuantity())
                .createdAt(product.getCreatedAt())
                .updatedAt(product.getUpdatedAt())
                .build();

    }
    private Product getProductOrThrow(Long id) {
        return productRepository.findById(id)
                .orElseThrow(()->new ProductNotFoundException("Product not found with id " +id));
    }
    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of(
            "id",
            "name",
            "price",
            "createdAt",
            "updatedAt",
            "stockQuantity",
            "category"
    );
}
