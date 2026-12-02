package com.example.shop_app.order.infrastructure;

import com.example.shop_app.order.domain.Order;
import com.example.shop_app.order.domain.OrderStatus;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

public final class OrderSpecification {

    private OrderSpecification(){}

    public static Specification<Order> filterBy(
            String query,
            OrderStatus status
    ){
        return ((root, query1, criteriaBuilder) -> {
            List<Predicate> predicates = new ArrayList<>();

            if(status != null){
                predicates.add(criteriaBuilder.equal(root.get("status"), status));
            }

            if(query != null && !query.isBlank()){
                String normalized = query.trim();

                String pattern = "%" + normalized.toLowerCase(Locale.ROOT) + "%";

                List<Predicate> search = new ArrayList<>();

                search.add(criteriaBuilder.like(criteriaBuilder.lower(root.get("orderNumber")), pattern));

                try {
                    UUID uuid = UUID.fromString(normalized);

                    search.add(criteriaBuilder.equal(root.get("id"), uuid));
                    search.add(criteriaBuilder.equal(root.get("customerId"), uuid));
                } catch (IllegalArgumentException  ignored) {
                }

                predicates.add(criteriaBuilder.or(search.toArray(predicates.toArray(new Predicate[0]))));
            }

            return criteriaBuilder.and(predicates.toArray(new Predicate[0]));
        });
    }


}
