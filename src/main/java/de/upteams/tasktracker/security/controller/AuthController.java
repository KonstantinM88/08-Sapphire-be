package de.upteams.tasktracker.security.controller;

import de.upteams.tasktracker.security.service.JwtTokenService;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.time.Duration;

import static de.upteams.tasktracker.security.constants.Constants.ACCESS_TOKEN_COOKIE;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthenticationManager authenticationManager;
    private final JwtTokenService jwtTokenService;

    // DTO для JSON-логина
    public record LoginRequest(String email, String password) {}

    /** Логин (JSON) */
    @PostMapping(value = "/login", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Void> loginJson(@RequestBody LoginRequest body, HttpServletResponse resp) {
        return doLogin(body.email(), body.password(), resp);
    }

    /** Логин (application/x-www-form-urlencoded) — если придёт форма */
    @PostMapping(value = "/login", consumes = MediaType.APPLICATION_FORM_URLENCODED_VALUE)
    public ResponseEntity<Void> loginForm(@RequestParam("email") String email,
                                          @RequestParam("password") String password,
                                          HttpServletResponse resp) {
        return doLogin(email, password, resp);
    }

    /** Текущий пользователь (для FE-гарда) */
    public record MeResponse(String email, String role) {}

    @GetMapping("/me")
    public MeResponse me(@AuthenticationPrincipal UserDetails user) {
        String role = user.getAuthorities().stream()
                .findFirst()
                .map(a -> a.getAuthority())
                .orElse(null);
        return new MeResponse(user.getUsername(), role);
    }

    /** Logout — гасим cookie */
    @PostMapping("/logout")
    public ResponseEntity<Void> logout(HttpServletResponse resp) {
        ResponseCookie cookie = ResponseCookie.from(ACCESS_TOKEN_COOKIE, "")
                .httpOnly(true)
                .secure(false)     // dev: false; prod: true (+ SameSite=None)
                .sameSite("Lax")
                .path("/")
                .maxAge(0)         // удалить
                .build();
        resp.setHeader(HttpHeaders.SET_COOKIE, cookie.toString());
        SecurityContextHolder.clearContext();
        return ResponseEntity.noContent().build();
    }

    // ===== private =====

    private ResponseEntity<Void> doLogin(String email, String password, HttpServletResponse resp) {
        Authentication auth = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(email, password)
        );
        SecurityContextHolder.getContext().setAuthentication(auth);

        // ВАЖНО: JwtTokenService ожидает username (String), а не UserDetails
        String username = ((UserDetails) auth.getPrincipal()).getUsername();
        String token = jwtTokenService.generateAccessToken(username);

        ResponseCookie cookie = ResponseCookie.from(ACCESS_TOKEN_COOKIE, token)
                .httpOnly(true)
                .secure(false)     // dev
                .sameSite("Lax")
                .path("/")
                .maxAge(Duration.ofDays(7))
                .build();

        resp.setHeader(HttpHeaders.SET_COOKIE, cookie.toString());
        return ResponseEntity.noContent().build(); // 204
    }
}
