package com.basha.ecommerce.service;

import com.basha.ecommerce.dto.ProductRequest;
import com.basha.ecommerce.dto.ProductResponse;
import com.basha.ecommerce.entity.Product;
import com.basha.ecommerce.exception.ProductNotFoundException;
import com.basha.ecommerce.repository.ProductRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.*;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProductServiceTest {
    @Mock
    private ProductRepository productRepository;

    @InjectMocks
    private ProductService productService;

    @Captor
    private ArgumentCaptor<Product> productArgumentCaptor;

    @Captor
    private ArgumentCaptor<Pageable> pageableArgumentCaptor;

    @Test
    void createProductShouldCreateProductSuccessfully() {
        ProductRequest productRequest = new ProductRequest();
        productRequest.setName("Test Product");
        productRequest.setPrice(BigDecimal.TEN);
        productRequest.setStockQuantity(5);

        // Return the same product instance that service passes to save (simulate repository behavior)
        when(productRepository.save(any(Product.class))).thenAnswer(invocation -> {
            Product p = invocation.getArgument(0);
            p.setId(1L);
            return p;
        });

        ProductResponse addedProduct = productService.createProduct(productRequest);

        verify(productRepository).save(productArgumentCaptor.capture());
        Product captured = productArgumentCaptor.getValue();

        assertAll(
                () -> assertNotNull(addedProduct),
                () -> assertEquals(1L, addedProduct.getId()),
                () -> assertEquals(productRequest.getName(), addedProduct.getName()),
                () -> assertEquals(productRequest.getPrice(), captured.getPrice()),
                () -> assertEquals(productRequest.getStockQuantity(), captured.getStockQuantity())
        );
    }

    @Test
    void getProductByIdShouldReturnProductSuccessfully() {
        Long productId = 1L;
        Product product = new Product();
        product.setId(productId);
        when(productRepository.findById(productId)).thenReturn(Optional.of(product));

        ProductResponse addedProduct = productService.getProductById(productId);

        verify(productRepository, times(1)).findById(productId);
        assertNotNull(addedProduct);
        assertEquals(productId, addedProduct.getId());
    }

    @Test
    void getProductByIdShouldThrowExceptionWhenProductNotFound() {
        Long productId = 1L;
        when(productRepository.findById(productId)).thenReturn(Optional.empty());

        ProductNotFoundException ex = assertThrows(ProductNotFoundException.class,
                () -> productService.getProductById(productId));

        assertEquals("Product not found with id 1", ex.getMessage());
        verify(productRepository).findById(productId);
        verify(productRepository, never()).save(any(Product.class));
    }

    @Test
    void getAllProductsShouldReturnAllProductsSuccessfully() {
        int pageNumber = 1;
        int pageSize = 10;
        String sortBy = "name";
        String sortDir = "desc";

        Pageable pageable = PageRequest.of(pageNumber, pageSize, Sort.by(Sort.Direction.DESC, sortBy));
        Product product = new Product();
        product.setName("Test Product");
        Page<Product> productPage = new PageImpl<>(List.of(product), pageable, 1);

        when(productRepository.findAll(any(Pageable.class))).thenReturn(productPage);

        Page<ProductResponse> pageResponse = productService.getAllProducts(pageNumber, pageSize, sortBy, sortDir);

        assertNotNull(pageResponse);
        assertEquals(pageNumber, pageResponse.getPageable().getPageNumber());
        assertEquals(pageSize, pageResponse.getPageable().getPageSize());
        assertEquals(product.getName(), pageResponse.getContent().get(0).getName());
        verify(productRepository).findAll(pageableArgumentCaptor.capture());

        Pageable capturedPageable = pageableArgumentCaptor.getValue();
        assertEquals(pageNumber, capturedPageable.getPageNumber());
        assertEquals(pageSize, capturedPageable.getPageSize());
        assertEquals(Sort.Direction.DESC, capturedPageable.getSort().getOrderFor(sortBy).getDirection());
    }

    @Test
    void getAllProductsShouldFallbackToIdWhenSortFieldInvalid() {
        int pageNumber = 0;
        int pageSize = 5;
        String invalidSort = "invalidField";

        Page<Product> emptyPage = new PageImpl<>(List.of(), PageRequest.of(pageNumber, pageSize), 0);
        when(productRepository.findAll(any(Pageable.class))).thenReturn(emptyPage);

        productService.getAllProducts(pageNumber, pageSize, invalidSort, "asc");

        verify(productRepository).findAll(pageableArgumentCaptor.capture());
        Pageable captured = pageableArgumentCaptor.getValue();
        assertNotNull(captured.getSort().getOrderFor("id"));
    }

    @Test
    void updateProductShouldUpdateProductSuccessfully() {
        ProductRequest productRequest = new ProductRequest();
        Long productId = 1L;
        productRequest.setName("Test Product");
        productRequest.setPrice(BigDecimal.TEN);
        productRequest.setStockQuantity(50);

        Product existingProduct = new Product();
        existingProduct.setName("Old Product");
        existingProduct.setPrice(BigDecimal.ONE);
        existingProduct.setStockQuantity(5);
        existingProduct.setId(productId);

        Product savedProduct = new Product();
        savedProduct.setId(productId);
        savedProduct.setName("Test Product");
        savedProduct.setPrice(productRequest.getPrice());
        savedProduct.setStockQuantity(50);

        when(productRepository.findById(productId)).thenReturn(Optional.of(existingProduct));
        when(productRepository.save(any(Product.class))).thenReturn(savedProduct);

        ProductResponse response = productService.updateProduct(productId, productRequest);

        verify(productRepository).findById(productId);
        verify(productRepository).save(productArgumentCaptor.capture());

        Product captured = productArgumentCaptor.getValue();

        assertAll(
                () -> assertEquals("Test Product", captured.getName()),
                () -> assertEquals(BigDecimal.TEN, captured.getPrice()),
                () -> assertEquals(50, captured.getStockQuantity())
        );

        assertAll(
                () -> assertNotNull(response),
                () -> assertEquals("Test Product", response.getName()),
                () -> assertEquals(BigDecimal.TEN, response.getPrice()),
                () -> assertEquals(50, response.getStockQuantity())
        );
    }

    @Test
    void updateProductShouldThrowExceptionWhenProductNotFound() {
        ProductRequest productRequest = new ProductRequest();
        Long productId = 1L;
        productRequest.setName("Test Product");
        productRequest.setPrice(BigDecimal.TEN);
        productRequest.setStockQuantity(5);

        when(productRepository.findById(productId)).thenReturn(Optional.empty());

        assertThrows(ProductNotFoundException.class, () -> productService.updateProduct(productId, productRequest));
        verify(productRepository, times(1)).findById(productId);
        verify(productRepository, times(0)).save(any(Product.class));
    }

    @Test
    void deleteProductShouldThrowExceptionWhenProductNotFound() {
        Long id = 1L;
        when(productRepository.findById(id)).thenReturn(Optional.empty());

        ProductNotFoundException ex = assertThrows(ProductNotFoundException.class, () -> productService.deleteProduct(id));
        assertEquals("Product not found with id 1", ex.getMessage());
        verify(productRepository, never()).delete(any());
    }

    @Test
    void deleteProductShouldDeleteProductSuccessfully() {
        Product product = new Product();
        product.setId(1L);
        when(productRepository.findById(1L)).thenReturn(Optional.of(product));
        doNothing().when(productRepository).delete(product);

        productService.deleteProduct(1L);

        verify(productRepository, times(1)).delete(product);
    }
}