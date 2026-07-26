package org.example.web;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * Rejects oversized request bodies on {@code /api/**} before Jackson materialises them.
 *
 * <p>This has to be a filter. The obvious-looking Spring properties don't cover it:
 * {@code server.tomcat.max-http-form-post-size} applies only to form-encoded bodies and
 * {@code spring.servlet.multipart.max-request-size} only to multipart uploads - neither
 * constrains {@code application/json}, which is all this API accepts. Confirmed empirically:
 * with both set to 64KB a 2MB JSON payload was still parsed and served normally.
 *
 * <p>Without this, an unauthenticated caller can make the server allocate megabytes per
 * request (e.g. a {@code Strategy} carrying a huge {@code placeBets} map) before any
 * validation runs, and multiply it by the servlet thread pool.
 *
 * <p>Requests sent with chunked encoding report no content length and are passed through;
 * Tomcat's own connection limits remain the backstop for those.
 */
@Component
public class RequestSizeLimitFilter extends OncePerRequestFilter {

    private final long maxBytes;

    public RequestSizeLimitFilter(@Value("${app.max-request-bytes:65536}") long maxBytes) {
        this.maxBytes = maxBytes;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        long declared = request.getContentLengthLong();
        if (declared > maxBytes) {
            response.setStatus(HttpStatus.PAYLOAD_TOO_LARGE.value());
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            response.getWriter().write(
                    "{\"error\":\"Request body too large (limit " + maxBytes + " bytes)\"}");
            return;
        }
        chain.doFilter(request, response);
    }

    /** Only guard the API; static assets and the SPA forward are unaffected. */
    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !request.getRequestURI().startsWith("/api/");
    }
}
