package com.example.shop_app.admin.application;

import com.example.shop_app.admin.api.dto.DashboardResponse;
import com.example.shop_app.catalog.domain.ProductStatus;
import com.example.shop_app.catalog.infrastructure.ProductRepository;
import com.example.shop_app.inventory.infrastructure.InventoryRepository;
import com.example.shop_app.order.domain.OrderStatus;
import com.example.shop_app.order.infrastructure.OrderRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class DashboardService {
    private final ProductRepository productRepository;
    private final InventoryRepository inventoryRepository;
    private final OrderRepository orderRepository;

    @Value("${shop.inventory.low-stock-threshold:5}")
    private int lowStockThreshold;

    @Transactional(readOnly = true)
    public DashboardResponse getDashboard(){

        var products = new DashboardResponse.ProductStatistics(
                productRepository.count(),
                productRepository.countByStatus(ProductStatus.PUBLISHED),
                productRepository.countByStatus(ProductStatus.DRAFT),
                productRepository.countByStatus(ProductStatus.ARCHIVED)
        );

        var inventory = new DashboardResponse.InventoryStatistics(
                inventoryRepository.countLowStock(lowStockThreshold, ProductStatus.PUBLISHED),
                inventoryRepository.countSoldOut(ProductStatus.PUBLISHED)
        );

        var orders = new DashboardResponse.OrderStatistics(
                orderRepository.countByStatus(OrderStatus.PENDING),
                orderRepository.countByStatus(OrderStatus.CONFIRMED),
                orderRepository.countByStatus(OrderStatus.PAID),
                orderRepository.countByStatus(OrderStatus.CANCELLED)
        );

        var revenue = orderRepository.calculateRevenueByCurrency(OrderStatus.PAID)
                .stream()
                .map(row -> new DashboardResponse.RevenueStatistics(row.getCurrency(), row.getAmount()))
                .toList();

        return new DashboardResponse(products, inventory, orders, revenue);
    }







}
