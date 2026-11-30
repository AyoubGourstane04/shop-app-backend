package com.example.shop_app.order.domain;

import com.example.shop_app.common.domain.BaseEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "orders")
@Getter
@Setter
@NoArgsConstructor
public class Order extends BaseEntity {

    @Column(name = "order_number", nullable = false, unique = true, length = 64)
    private String orderNumber;

    @Column(name = "customer_id", nullable = false)
    private UUID customerId;

    @Column(name = "status", nullable = false, length = 32)
    @Enumerated(EnumType.STRING)
    private OrderStatus status = OrderStatus.PENDING;

    @Column(name = "total_amount", nullable = false, precision = 12, scale = 2)
    private BigDecimal totalAmount;

    @Column(name = "currency", nullable = false, length = 3)
    private String currency = "MAD";

    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<OrderItem> items = new ArrayList<>();

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "shipping", columnDefinition = "JSONB")
    private ShippingAddress shipping;

    @Column(name = "checkout_key", length = 128, unique = true)
    private String checkoutKey;

    @Column(name = "is_guest", nullable = false)
    private boolean guest = false;

    @Column(name = "expires_at")
    private Instant expiresAt;


    public Order(UUID customerId, String currency){
        this.orderNumber = "ORD-" + UUID.randomUUID().toString().substring(0,8).toUpperCase();
        this.customerId = customerId;
        this.status = OrderStatus.PENDING;
        this.currency = currency != null ? currency : "MAD";
        this.totalAmount = BigDecimal.ZERO;
    }

    public void addItem(OrderItem item){
        items.add(item);
        item.setOrder(this);
        this.totalAmount = this.totalAmount.add(item.getUnitPrice().multiply(BigDecimal.valueOf(item.getQuantity())));
    }



}
