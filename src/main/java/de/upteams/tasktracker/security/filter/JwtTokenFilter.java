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
import org.springframework.http.HttpHeaders;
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

    @Override
    protected void doFilterInternal(
            @NonNull HttpServletRequest request,
            @NonNull HttpServletResponse response,
            @NonNull FilterChain filterChain
    ) throws ServletException, IOException {

        // 1) Достаём токен (cookie или Authorization: Bearer)
        final String token = resolveToken(request);
        final JwtTokenService.TokenType tokenType = JwtTokenService.TokenType.ACCESS;

        // 2) Нет токена — просто пропускаем дальше (анонимные/публичные пути обработает SecurityConfig)
        if (StringUtils.isBlank(token)) {
            filterChain.doFilter(request, response);
            return;
        }

        // 3) Проверяем токен и, если валиден, помещаем аутентификацию в контекст
        try {
            if (jwtTokenService.validateToken(token, tokenType)) {
                final String username = jwtTokenService.getUsernameFromToken(token, tokenType);
                final UserDetails userDetails = userDetailsService.loadUserByUsername(username);

                final UsernamePasswordAuthenticationToken auth =
                        new UsernamePasswordAuthenticationToken(userDetails, null, userDetails.getAuthorities());
                auth.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));

                SecurityContextHolder.getContext().setAuthentication(auth);
            }
        } catch (ExpiredJwtException ex) {
            // 4) Просрочен — просто очищаем контекст и не отвечаем 401 прямо отсюда
            SecurityContextHolder.clearContext();
        } catch (Exception ex) {
            // Любая ошибка парсинга/валидации — очищаем контекст и идём дальше
            SecurityContextHolder.clearContext();
        }

        filterChain.doFilter(request, response);
    }

    /**
     * Пытаемся найти токен сперва в cookie, затем в заголовке Authorization: Bearer ...
     */
    private String resolveToken(HttpServletRequest request) {
        // cookie
        Cookie cookie = WebUtils.getCookie(request, ACCESS_TOKEN_COOKIE);
        if (cookie != null && StringUtils.isNotBlank(cookie.getValue())) {
            return cookie.getValue();
        }
        // Authorization header
        String auth = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (StringUtils.isNotBlank(auth) && StringUtils.startsWith(auth, "Bearer ")) {
            return auth.substring("Bearer ".length());
        }
        return null;
    }
}
