package com.lms.loan.filter;

import com.lms.loan.config.RateLimitConfig;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

@Component
@RequiredArgsConstructor
public class RateLimitFilter extends OncePerRequestFilter {

    private final RateLimitConfig rateLimitConfig;
    private final Map<String, WindowCounter> buckets = new ConcurrentHashMap<>();

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        if (!rateLimitConfig.isEnabled()) {
            filterChain.doFilter(request, response);
            return;
        }

        LimitPolicy policy = resolvePolicy(request);
        if (policy == null) {
            filterChain.doFilter(request, response);
            return;
        }

        String key = requestKey(request, policy.scope());
        WindowCounter counter = buckets.computeIfAbsent(key, k -> new WindowCounter());
        int currentCount = counter.incrementWithin(policy.window());
        int remaining = Math.max(policy.limit() - currentCount, 0);

        response.setHeader("X-RateLimit-Limit", String.valueOf(policy.limit()));
        response.setHeader("X-RateLimit-Remaining", String.valueOf(remaining));

        if (currentCount > policy.limit()) {
            response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            response.getWriter().write("{\"success\":false,\"message\":\"Too many requests. Please retry after a minute.\"}");
            return;
        }

        filterChain.doFilter(request, response);
    }

    private LimitPolicy resolvePolicy(HttpServletRequest request) {
        String method = request.getMethod();
        String path = request.getRequestURI();

        if (HttpMethod.POST.matches(method) && "/api/auth/login".equals(path)) {
            return new LimitPolicy("LOGIN", rateLimitConfig.getLoginRequests(),
                    Duration.ofMinutes(rateLimitConfig.getLoginDurationMinutes()));
        }
        if (path.startsWith("/api/")) {
            return new LimitPolicy("API", rateLimitConfig.getApiRequests(),
                    Duration.ofMinutes(rateLimitConfig.getApiDurationMinutes()));
        }
        return null;
    }

    private String requestKey(HttpServletRequest request, String scope) {
        String forwardedFor = request.getHeader("X-Forwarded-For");
        String source = forwardedFor != null && !forwardedFor.isBlank()
                ? forwardedFor.split(",")[0].trim()
                : request.getRemoteAddr();
        return scope + ":" + source;
    }

    private record LimitPolicy(String scope, int limit, Duration window) {
    }

    private static final class WindowCounter {
        private final AtomicInteger count = new AtomicInteger(0);
        private Instant windowStart = Instant.now();

        synchronized int incrementWithin(Duration window) {
            Instant now = Instant.now();
            if (windowStart.plus(window).isBefore(now)) {
                windowStart = now;
                count.set(0);
            }
            return count.incrementAndGet();
        }
    }
}
