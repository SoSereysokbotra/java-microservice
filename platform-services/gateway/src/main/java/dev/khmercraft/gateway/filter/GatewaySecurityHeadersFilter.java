package dev.khmercraft.gateway.filter;

import java.net.URI;
import java.util.Set;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

@Component
public class GatewaySecurityHeadersFilter implements GlobalFilter, Ordered {

    private static final Set<String> USER_HEADERS = Set.of("X-User-Id", "X-User-Role", "X-Token-Version");

    @Override
    public int getOrder() {
        return -70;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest().mutate()
                .headers(headers -> USER_HEADERS.forEach(headers::remove))
                .build();

        if (isCookieMutation(request) && !sameOrigin(request)) {
            exchange.getResponse().setStatusCode(HttpStatus.FORBIDDEN);
            return exchange.getResponse().setComplete();
        }
        return chain.filter(exchange.mutate().request(request).build());
    }

    private boolean isCookieMutation(ServerHttpRequest request) {
        HttpMethod method = request.getMethod();
        if (method == null || method == HttpMethod.GET || method == HttpMethod.HEAD || method == HttpMethod.OPTIONS) {
            return false;
        }
        return request.getCookies().containsKey("khmercraft_access");
    }

    private boolean sameOrigin(ServerHttpRequest request) {
        String supplied = request.getHeaders().getOrigin();
        if (supplied == null) {
            String referer = request.getHeaders().getFirst("Referer");
            if (referer == null) {
                return false;
            }
            supplied = referer;
        }
        try {
            URI origin = URI.create(supplied);
            URI requestUri = request.getURI();
            return origin.getScheme() != null
                    && origin.getHost() != null
                    && origin.getScheme().equalsIgnoreCase(requestUri.getScheme())
                    && origin.getHost().equalsIgnoreCase(requestUri.getHost())
                    && effectivePort(origin) == effectivePort(requestUri);
        } catch (IllegalArgumentException ignored) {
            return false;
        }
    }

    private int effectivePort(URI uri) {
        if (uri.getPort() >= 0) {
            return uri.getPort();
        }
        return "https".equalsIgnoreCase(uri.getScheme()) ? 443 : 80;
    }
}
