package com.school.management.service;

import com.school.management.dto.AuthResponse;
import com.school.management.dto.LoginRequest;
import com.school.management.dto.RegisterRequest;
import com.school.management.dto.UserResponse;
import com.school.management.entity.Role;
import com.school.management.entity.User;
import com.school.management.exception.DuplicateResourceException;
import com.school.management.exception.InvalidCredentialsException;
import com.school.management.repository.RoleRepository;
import com.school.management.repository.UserRepository;
import com.school.management.security.JwtService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Registration + login. Passwords are BCrypt-hashed; raw passwords are
 * never stored or returned. Reuses existing seeded roles.
 */
@Service
public class AuthService {

    /** Public registration always assigns this seeded, non-privileged role. */
    public static final String DEFAULT_REGISTRATION_ROLE = "STUDENT";

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(UserRepository userRepository,
                       RoleRepository roleRepository,
                       PasswordEncoder passwordEncoder,
                       JwtService jwtService) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    @Transactional
    public UserResponse register(RegisterRequest request) {
        String username = request.username().trim();
        String email = request.email().trim();

        if (userRepository.existsByUsername(username)) {
            throw new DuplicateResourceException("Username '" + username + "' already exists");
        }
        if (userRepository.existsByEmail(email)) {
            throw new DuplicateResourceException("Email '" + email + "' already exists");
        }

        Role studentRole = roleRepository.findByRoleName(DEFAULT_REGISTRATION_ROLE)
                .orElseThrow(() -> new IllegalStateException(
                        "Seeded role '" + DEFAULT_REGISTRATION_ROLE + "' is missing"));

        User user = new User();
        user.setUsername(username);
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(request.password())); // BCrypt; raw password discarded
        user.setRole(studentRole);                                        // no arbitrary role from public input
        user.setActive(Boolean.TRUE);

        User saved = userRepository.save(user);
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        String identifier = request.username().trim();

        User user = userRepository.findByUsernameOrEmail(identifier, identifier)
                .orElseThrow(() -> new InvalidCredentialsException("Invalid username/email or password"));

        // Same error for unknown user, wrong password, and inactive account: don't reveal which.
        if (!Boolean.TRUE.equals(user.getActive())
                || !passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new InvalidCredentialsException("Invalid username/email or password");
        }

        String role = user.getRole() != null ? user.getRole().getRoleName() : null; // lazy role inside tx
        String token = jwtService.generateToken(user.getUsername(), user.getId(), role);

        return new AuthResponse(token, "Bearer", jwtService.getExpirationMs(), toResponse(user));
    }

    private UserResponse toResponse(User user) {
        String role = user.getRole() != null ? user.getRole().getRoleName() : null;
        return new UserResponse(
                user.getId(),
                user.getUsername(),
                user.getEmail(),
                role,
                Boolean.TRUE.equals(user.getActive()),
                user.getCreatedAt()
        );
    }
}
