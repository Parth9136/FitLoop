package com.fitloop.gateway.filter;

import io.jsonwebtoken.Claims;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.List;

@Component
@RequiredArgsConstructor
public class JwtAuthFilter implements GlobalFilter, Ordered {

    private final GatewayJwtService jwtService;

    @Value("${fitloop.gateway.dev-mode:true}")
    private boolean devMode;

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        String path = exchange.getRequest().getPath().value();
        if (path.startsWith("/api/auth") || path.startsWith("/actuator") || path.startsWith("/api/tryon/previews")) {
            return chain.filter(exchange);
        }

        String authorization = exchange.getRequest().getHeaders().getFirst(HttpHeaders.AUTHORIZATION);
        if (authorization != null && authorization.startsWith("Bearer ")) {
            try {
                Claims claims = jwtService.parse(authorization.substring(7));
                Object userId = claims.get("userId");
                Object roles = claims.get("roles");
                String rolesCsv = roles instanceof List<?> list
                        ? list.stream().map(String::valueOf).reduce((a, b) -> a + "," + b).orElse("CUSTOMER")
                        : "CUSTOMER";

                ServerWebExchange mutated = exchange.mutate()
                        .request(r -> r.headers(h -> {
                            h.set("X-User-Id", String.valueOf(userId));
                            h.set("X-User-Roles", rolesCsv);
                            h.set("X-User-Email", claims.getSubject());
                        }))
                        .build();
                return chain.filter(mutated);
            } catch (Exception ex) {
                return unauthorized(exchange);
            }
        }

        if (devMode && exchange.getRequest().getHeaders().getFirst("X-User-Id") != null) {
            return chain.filter(exchange);
        }
        return unauthorized(exchange);
    }

    private Mono<Void> unauthorized(ServerWebExchange exchange) {
        exchange.getResponse().setStatusCode(HttpStatus.UNAUTHORIZED);
        return exchange.getResponse().setComplete();
    }

    @Override
    public int getOrder() {
        return -100;
    }
}
