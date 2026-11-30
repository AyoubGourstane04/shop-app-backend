package com.example.shop_app.common.security;

import com.example.shop_app.users.domain.User;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.util.Date;
import java.util.UUID;

@Service
public class GuestCheckoutTokenService {

    @Value("${security.guest-checkout.secret-key}")
    private String secretKey;

    @Value("${security.guest-checkout.expiration-time}")
    private long expirationTime;

    public String generateToken(UUID orderId){
        long now = System.currentTimeMillis();

        return Jwts.builder()
                .subject(orderId.toString())
                .claim("purpose", "GUEST_CHECKOUT")
                .issuedAt(new Date(now))
                .expiration(new Date(now + expirationTime))
                .signWith(getSigningKey())
                .compact();
    }

    public boolean isTokenValid(String token, UUID orderId){
        if(token == null || token.isBlank()){
            return false;
        }

        try{
            Claims claims = Jwts.parser()
                    .verifyWith(getSigningKey())
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();

            return orderId.toString().equals(claims.getSubject())
                    && "GUEST_CHECKOUT".equals(
                            claims.get("purpose", String.class)
                    )
                    && claims.getExpiration() != null;
        }catch (JwtException | IllegalArgumentException ex){
            return false;
        }
    }


    private SecretKey getSigningKey() {
        return Keys.hmacShaKeyFor(
                Decoders.BASE64.decode(secretKey)
        );
    }


}
