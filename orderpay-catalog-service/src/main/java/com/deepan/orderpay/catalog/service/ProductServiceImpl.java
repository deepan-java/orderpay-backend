package com.deepan.orderpay.catalog.service;

import com.deepan.orderpay.catalog.aop.Audit;
import com.deepan.orderpay.catalog.dto.*;
import com.deepan.orderpay.catalog.entity.Category;
import com.deepan.orderpay.catalog.entity.Product;
import com.deepan.orderpay.catalog.entity.StockReleaseOperation;
import com.deepan.orderpay.catalog.exception.InsufficientStockException;
import com.deepan.orderpay.catalog.exception.InvalidRequestException;
import com.deepan.orderpay.catalog.exception.ResourceNotFoundException;
import com.deepan.orderpay.catalog.mapper.ProductMapper;
import com.deepan.orderpay.catalog.repository.CategoryRepository;
import com.deepan.orderpay.catalog.repository.ProductRepository;
import com.deepan.orderpay.catalog.specification.ProductSpecifications;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.deepan.orderpay.catalog.entity.StockReleaseOperation;
import com.deepan.orderpay.catalog.repository.StockReleaseOperationRepository;
import java.util.concurrent.atomic.AtomicBoolean;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.data.redis.core.StringRedisTemplate;
import java.time.Duration;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional(readOnly = true)
public class ProductServiceImpl implements ProductService {

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final ProductMapper productMapper;
    private final StockReleaseOperationRepository stockReleaseOperationRepository;
    private final CacheManager cacheManager;
    private final StringRedisTemplate redisTemplate;
    private final ProductCacheService productCacheService;

    @Audit(action = "product.create")
    @Override
    @Transactional
    public ProductResponse create(ProductRequest request) {
        Category category = findCategoryOrThrow(request.categoryId());
        Product saved = productRepository.save(productMapper.toEntity(request, category));
        evictNegativeCacheAfterCommit(String.valueOf(saved.getId()));
        return productMapper.toResponse(saved);
    }

    @Override
    public ProductResponse getById(Long id) {

        String negativeCacheKey = NEGATIVE_CACHE_PREFIX + id;

        // Step 1: Check negative cache.
        String cachedValue = redisTemplate.opsForValue()
                .get(negativeCacheKey);

        if (NOT_FOUND.equals(cachedValue)) {
            throw new ResourceNotFoundException("Product", id);
        }

        // Step 2: Use distributed-lock-based cache loading.
        try {
            return productCacheService.getOrLoad(id);

        } catch (ResourceNotFoundException ex) {

            // Step 3: Cache the missing product.
            redisTemplate.opsForValue()
                    .set(negativeCacheKey, NOT_FOUND, NEGATIVE_CACHE_TTL);

            throw ex;
        }
    }

    private static final List<String> SORTABLE_FIELDS = List.of("id", "name", "price", "stockQuantity");

    private static final String NEGATIVE_CACHE_PREFIX =
            "negative:product:";

    private static final String NOT_FOUND = "NOT_FOUND";

    private static final Duration NEGATIVE_CACHE_TTL =
            Duration.ofSeconds(60);

    @Override
    public PageResponse<ProductResponse> search(
            ProductSearchCriteria criteria,
            Pageable pageable) {

        validateCriteria(criteria);
        validateSort(pageable);

        Pageable stable = withStableOrder(pageable);

        Page<Product> page =
                productRepository.findAll(
                        ProductSpecifications.from(criteria),
                        stable
                );

        return PageResponse.from(
                page.map(productMapper::toResponse)
        );
    }

    private void validateSort(Pageable pageable) {
        pageable.getSort().forEach(order -> {
            if (!SORTABLE_FIELDS.contains(order.getProperty())) {
                throw new InvalidRequestException(
                        "Cannot sort by '" + order.getProperty() + "'. Allowed fields: " + SORTABLE_FIELDS);
            }
        });
    }

    private Pageable withStableOrder(Pageable pageable) {
        if (pageable.getSort().getOrderFor("id") != null) {
            return pageable;
        }
        return PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), pageable.getSort().and(Sort.by("id")));
    }

    private void validateCriteria(ProductSearchCriteria c) {

        if (c.minPrice() != null && c.minPrice().signum() < 0) {
            throw new InvalidRequestException(
                    "minPrice cannot be negative");
        }

        if (c.maxPrice() != null && c.maxPrice().signum() < 0) {
            throw new InvalidRequestException(
                    "maxPrice cannot be negative");
        }

        if (c.minPrice() != null
                && c.maxPrice() != null
                && c.minPrice().compareTo(c.maxPrice()) > 0) {

            throw new InvalidRequestException(
                    "minPrice cannot be greater than maxPrice");
        }
    }

    @Audit(action = "product.update")
    @Override
    @Transactional
    public ProductResponse update(Long id, ProductRequest request) {
        Product product = findProductOrThrow(id);
        Category category = findCategoryOrThrow(request.categoryId());
        productMapper.updateEntity(product, request, category);
        evictProductCacheAfterCommit(id);
        return productMapper.toResponse(product);   // no save() needed: dirty checking
    }

    @Audit(action = "product.delete")
    @Override
    @Transactional
    public void delete(Long id) {
        productRepository.delete(findProductOrThrow(id));
        evictProductCacheAfterCommit(id);
    }

    @Audit(action = "product.patch")
    @Override
    @Transactional
    public ProductResponse patch(Long id, ProductPatchRequest request) {
        Product product = findProductOrThrow(id);
        boolean changed = false;

        if (request.name() != null) {
            product.setName(request.name().trim());
            changed = true;
        }
        if (request.description() != null) {
            product.setDescription(request.description());
            changed = true;
        }
        if (request.price() != null) {
            product.setPrice(request.price());
            changed = true;
        }
        if (request.stockQuantity() != null) {
            product.setStockQuantity(request.stockQuantity());
            changed = true;
        }
        if (request.categoryId() != null) {
            product.setCategory(findCategoryOrThrow(request.categoryId()));
            changed = true;
        }
        if (!changed) {
            throw new InvalidRequestException("At least one field must be provided");
        }
        evictProductCacheAfterCommit(id);
        return productMapper.toResponse(product);   // dirty checking writes the UPDATE
    }

    private Product findProductOrThrow(Long id) {
        return productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product", id));
    }

    private Category findCategoryOrThrow(Long id) {
        return categoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Category", id));
    }

    @Override
    public PageResponse<ProductResponse> searchByCategory(Long categoryId, Pageable pageable) {
        findCategoryOrThrow(categoryId);                      // 404 if the category doesn't exist
        return search(new ProductSearchCriteria(null, categoryId, null, null), pageable);
    }

    @Override
    public List<CheapestProductResponse> cheapestPerCategory() {
        return productRepository.findCheapestPerCategory()
                .stream()
                .map(r -> new CheapestProductResponse(
                        r.getCategoryId(),
                        r.getCategoryName(),
                        r.getProductId(),
                        r.getProductName(),
                        r.getPrice()
                ))
                .toList();
    }
    @Override
    public PageResponse<ProductResponse> lowStock(
            int threshold, Pageable pageable) {

        if (threshold < 0) {
            throw new InvalidRequestException(
                    "threshold cannot be negative");
        }

        // The query defines its own order.
        Pageable paging = PageRequest.of(
                pageable.getPageNumber(),
                pageable.getPageSize()
        );

        return PageResponse.from(
                productRepository.findLowStock(threshold, paging)
                        .map(productMapper::toResponse)
        );
    }

    @Audit(action = "product.adjust-prices")
    @Override
    @Transactional
    public PriceAdjustmentResult adjustPrices(
            Long categoryId, BigDecimal percent) {

        findCategoryOrThrow(categoryId);

        BigDecimal factor = BigDecimal.ONE.add(
                percent.divide(BigDecimal.valueOf(100))
        );

        int updated = productRepository.adjustPriceByCategory(
                categoryId,
                factor,
                Instant.now());
        clearProductCacheAfterCommit();
        return new PriceAdjustmentResult(categoryId, updated);
    }

    @Override
    public List<CategoryPriceStats> priceStats() {
        return productRepository.priceStatsByCategory();
    }

    @Audit(action = "product.reserve-stock")
    @Override
    @Transactional
    public StockReservationResponse reserveStock(Long id, int quantity) {
        Product product = findProductOrThrow(id);
        product.reserve(quantity);           // dirty checking writes the UPDATE at commit
        evictProductCacheAfterCommit(id);
        return new StockReservationResponse(product.getId(), quantity, product.getStockQuantity());
    }

    @Override
    @Transactional
    public StockReservationResponse reserveStockPessimistic(
            Long id, int quantity) {

        Product product = productRepository.findByIdForUpdate(id)
                .orElseThrow(
                        () -> new ResourceNotFoundException("Product", id)
                );
        product.reserve(quantity);
        evictProductCacheAfterCommit(id);
        return new StockReservationResponse(
                product.getId(),
                quantity,
                product.getStockQuantity()
        );
    }
    @Override
    @Transactional
    public StockReservationResponse reserveStockAtomic(
            Long id, int quantity) {

        if (quantity <= 0) {
            throw new InvalidRequestException(
                    "quantity must be positive"
            );
        }

        int updated = productRepository.decrementStockIfAvailable(
                id,
                quantity,
                Instant.now()
        );

        if (updated == 1) {
            int remainingStock = productRepository.findStockById(id);
            evictProductCacheAfterCommit(id);
            return new StockReservationResponse(
                    Math.toIntExact(id),
                    quantity,
                    remainingStock
            );
        }

        // No rows updated: check whether the product exists.
        Product product = findProductOrThrow(id);

        // Product exists, but its stock was insufficient.
        throw new InsufficientStockException(
                id,
                quantity,
                product.getStockQuantity()
        );
    }


    @Override
    @Transactional
    public StockReleaseResponse releaseStockAtomic(
            Long id,
            int quantity,
            String idempotencyKey) {
        if (quantity <= 0) {
            throw new InvalidRequestException(
                    "quantity must be positive"
            );
        }
        if (idempotencyKey == null || idempotencyKey.isBlank()) {
            throw new InvalidRequestException(
                    "Idempotency-Key must not be empty"
            );
        }
        // 1. Check whether this operation was already processed
        var existingOperation =
                stockReleaseOperationRepository
                        .findByIdempotencyKey(idempotencyKey);
        if (existingOperation.isPresent()) {
            StockReleaseOperation operation = existingOperation.get();
            // 2. Prevent reusing the same key for different details
            if (!operation.getProductId().equals(id)
                    || !operation.getQuantity().equals(quantity)) {

                throw new InvalidRequestException(
                        "Idempotency key already used with different request details"
                );
            }
            // 3. Return the existing result without increasing stock again
            // 3. Return the existing result without increasing stock again
            return new StockReleaseResponse(
                    Math.toIntExact(id),
                    quantity,
                    productRepository.findStockById(id)
            );
        }
        // 4. Increase stock atomically
        int updated = productRepository.incrementStock(
                id,
                quantity,
                Instant.now()
        );
        if (updated == 0) {
            throw new ResourceNotFoundException("Product", id);
        }
        evictProductCacheAfterCommit(id);
        // 5. Save the operation record in the same transaction
        StockReleaseOperation operation = new StockReleaseOperation();
        operation.setIdempotencyKey(idempotencyKey);
        operation.setProductId(id);
        operation.setQuantity(quantity);
        operation.setCreatedAt(Instant.now());
        stockReleaseOperationRepository.save(operation);
        // 6. Get updated stock
        int remainingStock = productRepository.findStockById(id);
        return new StockReleaseResponse(
                Math.toIntExact(id),
                quantity,
                remainingStock
        );
    }

    private void evictProductCacheAfterCommit(Long productId) {
        Cache cache = cacheManager.getCache("productById");
        if (cache == null) {
            return;
        }
        Runnable eviction = () -> cache.evict(productId);
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(
                    new TransactionSynchronization() {
                        @Override
                        public void afterCommit() {
                            eviction.run();
                        }
                    }
            );
        } else {
            eviction.run();
        }
    }

    private void clearProductCacheAfterCommit() {
        Cache cache = cacheManager.getCache("productById");
        if (cache == null) {
            return;
        }
        Runnable eviction = cache::clear;
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(
                    new TransactionSynchronization() {
                        @Override
                        public void afterCommit() {
                            eviction.run();
                        }
                    }
            );
        } else {
            eviction.run();
        }
    }

    private void evictNegativeCacheAfterCommit(String productId) {

        Runnable eviction = () ->
                redisTemplate.delete(NEGATIVE_CACHE_PREFIX + productId);

        if (TransactionSynchronizationManager.isSynchronizationActive()) {

            TransactionSynchronizationManager.registerSynchronization(
                    new TransactionSynchronization() {
                        @Override
                        public void afterCommit() {
                            eviction.run();
                        }
                    }
            );

        } else {
            eviction.run();
        }
    }

}