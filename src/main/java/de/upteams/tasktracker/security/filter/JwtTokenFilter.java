package de.upteams.tasktracker.security.filter;

import de.upteams.tasktracker.security.service.CustomUserDetailsService;
import de.upteams.tasktracker.security.service.JwtTokenService;
import io.jsonwebtoken.ExpiredJwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.springframework.lang.NonNull;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.util.WebUtils;

import java.io.IOException;

import static de.upteams.tasktracker.security.constants.Constants.ACCESS_TOKEN_COOKIE;

@Component
@RequiredArgsConstructor
public class JwtTokenFilter extends OncePerRequestFilter {

    private final CustomUserDetailsService userDetailsService;
    private final JwtTokenService jwtTokenService;

    // ---------- (1) ИСКЛЮЧЕНИЯ ДЛЯ ПУБЛИЧНЫХ ПУТЕЙ ----------
    // Если запрос совпадает с одним из публичных путей, фильтр НЕ запускается
    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        final String p = request.getServletPath();
        final String m = request.getMethod();

        // Public coupon endpoint
        if ("POST".equals(m) && ("/api/v1/coupons/request".equals(p) || "/api/v1/coupons/request/".equals(p))) return true;
        if ("GET".equals(m) && ("/api/v1/coupons/request".equals(p) || "/api/v1/coupons/request/".equals(p))) return true;

        // Auth / registration
        if ("POST".equals(m) && "/api/v1/auth/login".equals(p)) return true;
        if ("POST".equals(m) && "/api/v1/auth/refresh-token".equals(p)) return true;
        if ("POST".equals(m) && "/api/v1/auth/logout".equals(p)) return true;
        if ("POST".equals(m) && "/api/v1/users/register".equals(p)) return true;
        if ("GET".equals(m)  && p.startsWith("/api/v1/users/confirm/")) return true;



        // Swagger
        if ("GET".equals(m) && (p.startsWith("/v3/api-docs") || p.startsWith("/swagger-ui") || "/swagger-ui.html".equals(p))) return true;

        // System error path
        if ("/error".equals(p)) return true;

        return false;
    }

    // ---------------------------------------------------------

    @Override
    protected void doFilterInternal(
            @NonNull HttpServletRequest request,
            @NonNull HttpServletResponse response,
            @NonNull FilterChain filterChain
    ) throws ServletException, IOException {
        String token = resolveToken(request);
        final JwtTokenService.TokenType tokenType = JwtTokenService.TokenType.ACCESS;

        if (StringUtils.isNoneBlank(token)) {
            try {
                if (jwtTokenService.validateToken(token, tokenType)) {
                    final String username = jwtTokenService.getUsernameFromToken(token, tokenType);
                    final UserDetails userDetails = userDetailsService.loadUserByUsername(username);
                    UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(
                            userDetails,
                            null,
                            userDetails.getAuthorities()
                    );
                    auth.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                    SecurityContextHolder.getContext().setAuthentication(auth);

                }
            } catch (ExpiredJwtException ex) {
                // ---------- (2) БОЛЬШЕ НЕ ОТДАЁМ 401 ИЗ ФИЛЬТРА ----------
                SecurityContextHolder.clearContext();
                // Никакого response.setStatus(401) и return; — просто пропускаем дальше
            } catch (Exception ex) {
                // Любая другая ошибка парсинга/валидации токена — не аутентифицируем и идём дальше
                SecurityContextHolder.clearContext();
            }
            /*    response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                return;     */

        }

        filterChain.doFilter(request, response);
    }

    /**
     * Extracts JWT token from Authorization header or cookie.
     */
    private String resolveToken(HttpServletRequest request) {
        Cookie cookie = WebUtils.getCookie(request, ACCESS_TOKEN_COOKIE);
        if (cookie != null) {
            return cookie.getValue();
        } else {
            return null;
        }
    }
}
