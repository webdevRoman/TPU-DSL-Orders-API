package ru.rgrabelnikov.ordersapi.configuration;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.UUID;

import static net.logstash.logback.argument.StructuredArguments.kv;

/**
 * Извлекает request_id из заголовка X-Request-ID (или генерирует новый),
 * кладёт его в MDC (чтобы попасть во все JSON-логи запроса) и пишет
 * события request_started / request_finished.
 */
@Slf4j
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class RequestLoggingFilter extends OncePerRequestFilter {

    public static final String REQUEST_ID_HEADER = "X-Request-ID";
    public static final String MDC_REQUEST_ID = "request_id";

    /**
     * Технические ручки (метрики, health) не логируем, чтобы не засорять индекс.
     */
    @Override
    protected boolean shouldNotFilter(final HttpServletRequest request) {
        final String uri = request.getRequestURI();
        return uri.startsWith("/actuator") || uri.startsWith("/internal");
    }

    @Override
    protected void doFilterInternal(final HttpServletRequest request,
                                    final HttpServletResponse response,
                                    final FilterChain filterChain) throws ServletException, IOException {
        String requestId = request.getHeader(REQUEST_ID_HEADER);
        if (requestId == null || requestId.isBlank()) {
            requestId = UUID.randomUUID().toString();
        }
        response.setHeader(REQUEST_ID_HEADER, requestId);

        MDC.put(MDC_REQUEST_ID, requestId);
        final long startedAt = System.nanoTime();
        try {
            log.info("Request started",
                    kv("event", "request_started"),
                    kv("method", request.getMethod()),
                    kv("route", request.getRequestURI()));

            filterChain.doFilter(request, response);
        } finally {
            final long durationMs = (System.nanoTime() - startedAt) / 1_000_000;
            log.info("Request finished",
                    kv("event", "request_finished"),
                    kv("method", request.getMethod()),
                    kv("route", request.getRequestURI()),
                    kv("status", response.getStatus()),
                    kv("duration_ms", durationMs));
            MDC.remove(MDC_REQUEST_ID);
        }
    }

    public static String currentRequestId() {
        return MDC.get(MDC_REQUEST_ID);
    }
}
