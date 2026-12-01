package com.iatechnology.platform.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Clock;

/**
 * Limite le débit des routes d'authentification par adresse IP (cahier des charges §5.2.2).
 * En production, le proxy doit réécrire l'en-tête X-Forwarded-For, sinon il peut être falsifié.
 */
@Component
public class AuthRateLimitFilter extends OncePerRequestFilter {

    private final AttemptLimiter limiter;

    public AuthRateLimitFilter(@Value("${app.rate-limit.auth-per-minute:20}") int perMinute) {
        this.limiter = new AttemptLimiter(perMinute, 60_000, Clock.systemUTC());
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String uri = request.getRequestURI();
        return !"POST".equals(request.getMethod())
                || !(uri.contains("/api/v1/auth/") || uri.endsWith("/api/public/contact"));
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String key = request.getRemoteAddr();
        long wait = limiter.retryAfterSeconds(key);
        if (wait > 0) {
            response.setStatus(429);
            response.setHeader("Retry-After", String.valueOf(wait));
            response.setContentType("application/json;charset=UTF-8");
            response.getWriter().write("{\"message\":\"Trop de tentatives. Réessayez dans " + wait + " secondes.\"}");
            return;
        }
        limiter.record(key);
        chain.doFilter(request, response);
    }
}
