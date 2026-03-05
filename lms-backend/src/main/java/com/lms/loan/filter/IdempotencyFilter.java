package com.lms.loan.filter;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.lms.loan.constant.IdempotencyConstants;
import com.lms.loan.dto.request.IdempotencyMetaRequest;
import com.lms.loan.dto.response.ApiResponse;
import com.lms.loan.dto.response.IdempotencyCachedResponse;
import com.lms.loan.exception.IdempotencyKeyMismatchException;
import com.lms.loan.service.IdempotencyService;
import com.lms.loan.util.RequestHashUtil;

import jakarta.servlet.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.util.ContentCachingResponseWrapper;

import java.io.IOException;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.Optional;

@Component
@RequiredArgsConstructor
@Slf4j
public class IdempotencyFilter implements Filter {

    private final IdempotencyService idempotencyService;
    private final ObjectMapper objectMapper;

    @Override
    public void doFilter(
            ServletRequest request,
            ServletResponse response,
            FilterChain chain)
            throws IOException, ServletException {

        HttpServletRequest httpReq = (HttpServletRequest) request;
        HttpServletResponse httpRes = (HttpServletResponse) response;

        // Apply only for POST requests
        if (!"POST".equalsIgnoreCase(httpReq.getMethod())) {
            chain.doFilter(request, response);
            return;
        }

        String key = httpReq.getHeader(IdempotencyConstants.IDEMPOTENCY_KEY_HEADER);

        if (key == null || key.isBlank()) {
            chain.doFilter(request, response);
            return;
        }

        // Wrap request to read body
        CachedBodyHttpServletRequest wrappedRequest =
                new CachedBodyHttpServletRequest(httpReq);

        String requestBody = wrappedRequest.getCachedBody();

        // Generate hash including body
        String requestHash = RequestHashUtil.generateHash(
                requestBody,
                httpReq.getRequestURI(),
                httpReq.getMethod()
        );

        log.info("Checking idempotency key: {}", key);

        Optional<IdempotencyCachedResponse> cached;

        try {
            cached = idempotencyService.checkRequest(
                    new IdempotencyMetaRequest(
                            key,
                            requestHash,
                            httpReq.getRequestURI(),
                            httpReq.getMethod()
                    )
            );
        } catch (IdempotencyKeyMismatchException ex) {

            log.error("Idempotency mismatch detected for key: {}", key);

            httpRes.setStatus(HttpServletResponse.SC_CONFLICT);
            httpRes.setContentType("application/json");

            String errorJson = objectMapper.writeValueAsString(
                    ApiResponse.error(
                            "IDEMPOTENCY_KEY_MISMATCH",
                            ex.getMessage()
                    )
            );

            httpRes.getWriter().write(errorJson);
            return;
        }

        // If cached response exists → return it
        if (cached.isPresent()) {

            log.info("Returning cached response for key: {}", key);

            IdempotencyCachedResponse cachedResponse = cached.get();

            httpRes.setStatus(cachedResponse.getHttpStatus());
            httpRes.setContentType("application/json");
            httpRes.getWriter().write(cachedResponse.getResponseBody());
            return;
        }

        // Use caching wrapper to safely capture both writer/outputStream responses
        ContentCachingResponseWrapper responseWrapper =
                new ContentCachingResponseWrapper(httpRes);

        chain.doFilter(wrappedRequest, responseWrapper);

        int status = responseWrapper.getStatus();
        Charset responseCharset = responseWrapper.getCharacterEncoding() != null
                ? Charset.forName(responseWrapper.getCharacterEncoding())
                : StandardCharsets.UTF_8;
        String responseBody = new String(responseWrapper.getContentAsByteArray(), responseCharset);

        // Save only successful responses
        if (status == HttpServletResponse.SC_OK ||
                status == HttpServletResponse.SC_CREATED) {

            log.info("Saving idempotency record for key: {}", key);

            idempotencyService.saveResponse(
                    key,
                    requestHash,
                    status,
                    responseBody
            );
        } else {
            log.warn("Not saving idempotency record due to status: {}", status);
        }

        // Ensure cached body is written exactly once to the real response.
        responseWrapper.copyBodyToResponse();
    }
}
