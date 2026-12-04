package com.school.management.controller;

import com.school.management.dto.AuthResponse;
import com.school.management.dto.LoginRequest;
import com.school.management.dto.RegisterRequest;
import com.school.management.dto.UserResponse;
import com.school.management.security.JwtService;
import com.school.management.security.TokenDenylist;
import com.school.management.security.UserPrincipal;
import com.school.management.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private static final String AUTH_HEADER = "Authorization";
    private static final String BEARER_PREFIX = "Bearer ";

    private final AuthService authService;
    private final JwtService jwtService;
    private final TokenDenylist tokenDenylist;

    public AuthController(AuthService authService, JwtService jwtService, TokenDenylist tokenDenylist) {
        this.authService = authService;
        this.jwtService = jwtService;
        this.tokenDenylist = tokenDenylist;
    }

    /**
     * PUBLIC. Creates a STUDENT account. No role field is accepted;
     * any "role" in the body is ignored. Duplicate username/email -> 409.
     */
    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponse register(@Valid @RequestBody RegisterRequest request) {
        return authService.register(request);
    }

    /** PUBLIC. Returns a JWT on valid credentials; 401 otherwise. */
    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }

    /** Authenticated. Current user's public profile. */
    @GetMapping("/me")
    @PreAuthorize("isAuthenticated()")
    public UserResponse me(@AuthenticationPrincipal UserPrincipal principal) {
        return new UserResponse(
                principal.getId(),
                principal.getUsername(),
                principal.getEmail(),
                principal.getRoleName(),
                principal.isActive(),
                principal.getCreatedAt()
        );
    }

    /**
     * Authenticated. Logout: revoke the current token's jti so it can no
     * longer be used. Stateless JWT cannot be un-issued; revocation is
     * server-side (in-memory denylist) + short token expiry. 204.
     */
    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("isAuthenticated()")
    public void logout(HttpServletRequest request) {
        String header = request.getHeader(AUTH_HEADER);
        if (header != null && header.startsWith(BEARER_PREFIX)) {
            String token = header.substring(BEARER_PREFIX.length()).trim();
            Map<String, Object> claims = jwtService.parseAndValidate(token);
            if (claims != null) {
                tokenDenylist.revoke(jwtService.getJti(claims), jwtService.getExpirationMillis(claims));
            }
        }
    }
}
