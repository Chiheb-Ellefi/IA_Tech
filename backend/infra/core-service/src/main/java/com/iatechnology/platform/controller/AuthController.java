package com.iatechnology.platform.controller;

import com.iatechnology.platform.dto.AuthResponse;
import com.iatechnology.platform.dto.LoginRequest;
import com.iatechnology.platform.dto.RegisterRequest;
import com.iatechnology.platform.entity.Role;
import com.iatechnology.platform.exception.ConflictException;
import com.iatechnology.platform.entity.User;
import com.iatechnology.platform.repository.UserRepository;
import com.iatechnology.platform.security.AttemptLimiter;
import com.iatechnology.platform.security.JwtUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

import java.time.Clock;
import java.util.Locale;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthenticationManager authenticationManager;
    private final UserDetailsService userDetailsService;
    private final JwtUtil jwtUtil;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    /** 5 échecs par compte sur 15 minutes, quelle que soit l'adresse d'origine. */
    private final AttemptLimiter failedLogins = new AttemptLimiter(5, 15 * 60_000, Clock.systemUTC());

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@RequestBody LoginRequest request) {
        String account = String.valueOf(request.getEmail()).trim().toLowerCase(Locale.ROOT);
        long wait = failedLogins.retryAfterSeconds(account);
        if (wait > 0) {
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,
                    "Trop d'échecs de connexion. Réessayez dans " + ((wait + 59) / 60) + " minute(s).");
        }
        try {
            authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(request.getEmail(), request.getPassword())
            );
        } catch (AuthenticationException e) {
            failedLogins.record(account);
            throw e;
        }
        failedLogins.reset(account);

        final UserDetails userDetails = userDetailsService.loadUserByUsername(request.getEmail());
        final String jwt = jwtUtil.generateToken(userDetails);
        User user = userRepository.findByEmail(request.getEmail()).get();

        return ResponseEntity.ok(AuthResponse.builder()
                .token(jwt)
                .username(user.getUsername())
                .role("ROLE_" + user.getRole().name())
                .build());
    }

    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(@RequestBody RegisterRequest request) {
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new ConflictException("Cet email est déjà utilisé.");
        }
        if (userRepository.existsByUsername(request.getUsername())) {
            throw new ConflictException("Ce nom d'utilisateur est déjà pris.");
        }

        User user = User.builder()
                .username(request.getUsername())
                .email(request.getEmail())
                .nom(request.getNom())
                .prenom(request.getPrenom())
                .password(passwordEncoder.encode(request.getPassword()))
                .role(Role.UTILISATEUR) // default role
                .build();

        userRepository.save(user);

        final String jwt = jwtUtil.generateToken(user);

        return ResponseEntity.ok(AuthResponse.builder()
                .token(jwt)
                .username(user.getUsername())
                .role("ROLE_" + user.getRole().name())
                .build());
    }
}
