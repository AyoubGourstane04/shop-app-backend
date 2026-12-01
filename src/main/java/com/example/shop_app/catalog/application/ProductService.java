package com.example.shop_app.catalog.application;

import com.example.shop_app.catalog.api.dto.CreateProductRequest;
import com.example.shop_app.catalog.api.dto.ProductResponse;
import com.example.shop_app.catalog.domain.Product;
import com.example.shop_app.catalog.domain.ProductStatus;
import com.example.shop_app.catalog.infrastructure.ProductRepository;
import com.example.shop_app.catalog.infrastructure.ProductSpecification;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class ProductService {
    private final ProductRepository productRepository;

    @Transactional
    public ProductResponse createProduct(CreateProductRequest request){
        if(productRepository.existsBySku(request.sku())){
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Product with SKU " + request.sku() + " already exists"
            );
        }

        Product product = new Product(
                request.sku(),
                request.name(),
                request.description(),
                request.price(),
                request.currency(),
                request.imageUrl(),
                request.categoryId(),
                request.isFeatured() != null && request.isFeatured()
        );

        Product saved = productRepository.save(product);
        return ProductResponse.fromEntity(saved);
    }

    @Transactional(readOnly = true)
    public Page<ProductResponse> getProducts(
            String query,
            String categoryId,
            BigDecimal minPrice,
            BigDecimal maxPrice,
            Boolean featured,
            Pageable pageable
    ){
        Specification<Product> spec = ProductSpecification.filterBy(
                query,
                categoryId,
                minPrice,
                maxPrice,
                featured,
                ProductStatus.PUBLISHED
        );

        return productRepository.findAll(spec, pageable)
                .map(ProductResponse::fromEntity);
    }


    @Transactional(readOnly = true)
    @Cacheable(value = "products", key = "#id")
    public ProductResponse getProductById(UUID id){
        log.info("Cache miss for product id: {}. Fetching from Database...", id);
        return productRepository.findById(id)
                .filter(product -> product.getStatus() == ProductStatus.PUBLISHED)
                .map(ProductResponse::fromEntity)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Product not found with id: " + id
                ));
    }

    @Transactional(readOnly = true)
    public ProductResponse getProductForCheckout(UUID id){
        return productRepository.findById(id)
                .filter(product -> product.getStatus() == ProductStatus.PUBLISHED)
                .map(ProductResponse::fromEntity)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Product not found with id: " + id
                ));
    }

    @Transactional(readOnly = true)
    public Page<ProductResponse> getAdminProducts(String query, String categoryId, ProductStatus status, Pageable pageable){
        Specification<Product> spec = ProductSpecification.filterBy(
                query,
                categoryId,
                null,
                null,
                null,
                status
        );

        return productRepository.findAll(spec, pageable)
                .map(ProductResponse::fromEntity);
    }

    @Transactional(readOnly = true)
    public ProductResponse getAdminProductById(UUID id){
        return ProductResponse.fromEntity(
                findProductOrThrow(id)
        );
    }

    @Transactional
    @CacheEvict(value = "products", key = "#id")
    public ProductResponse updateProduct(UUID id, CreateProductRequest request){
        Product product = findProductOrThrow(id);

        if(productRepository.existsBySkuAndIdNot(request.sku(), id)){
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Product SKU already exists"
            );
        }

        product.setSku(request.sku());
        product.setName(request.name());
        product.setDescription(request.description());
        product.setPrice(request.price());
        product.setCurrency(request.currency());
        product.setImageUrl(request.imageUrl());
        product.setCategoryId(request.categoryId());
        product.setFeatured(request.isFeatured());

        Product updated = saveProduct(product);

        return ProductResponse.fromEntity(updated);
    }

    @Transactional
    @CacheEvict(value = "products", key = "#id")
    public ProductResponse updateProductStatus(UUID id, ProductStatus targetStatus){
        Product product = findProductOrThrow(id);

        ProductStatus currentStatus = product.getStatus();

        if(currentStatus == targetStatus){
            return ProductResponse.fromEntity(product);
        }

        if(!isValidTransition(currentStatus, targetStatus)){
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Invalid product status transition"
            );
        }

        product.setStatus(targetStatus);

        Product updated = saveProduct(product);

        return ProductResponse.fromEntity(updated);
    }

    private boolean isValidTransition(ProductStatus current, ProductStatus target) {
        return switch (current) {
            case DRAFT -> target == ProductStatus.ARCHIVED || target == ProductStatus.PUBLISHED;
            case PUBLISHED -> target == ProductStatus.ARCHIVED || target == ProductStatus.DRAFT;
            case ARCHIVED -> target == ProductStatus.DRAFT;
        };
    }


    private Product saveProduct(Product product) {
        try{
            return productRepository.saveAndFlush(product);
        }catch (DataIntegrityViolationException ex){
            if(ex.getCause() instanceof ConstraintViolationException violation
                && "products_sku_key".equals(violation.getConstraintName())
            ){
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Product SKU already exists"
                );
            }
            throw  ex;
        }
    }

    private Product findProductOrThrow(UUID id) {
        return productRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Product not found with id: " + id
                ));
    }



}
