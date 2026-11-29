package com.example.shop_app.order.domain;

public record ShippingAddress(
     String firstName,
     String lastName,
     String email,
     String phone,
     String address,
     String city,
     String postalCode,
     String country
) {}
