package com.yashtony.vaultline.service;

import com.yashtony.vaultline.domain.Account;
import com.yashtony.vaultline.domain.Role;
import com.yashtony.vaultline.domain.User;
import com.yashtony.vaultline.dto.AuthResponse;
import com.yashtony.vaultline.dto.LoginRequest;
import com.yashtony.vaultline.dto.RefreshRequest;
import com.yashtony.vaultline.dto.RegisterRequest;
import com.yashtony.vaultline.exception.BusinessException;
import com.yashtony.vaultline.repository.AccountRepository;
import com.yashtony.vaultline.repository.UserRepository;
import com.yashtony.vaultline.security.JwtService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;

@Service
@RequiredArgsConstructor
public class AuthService {

    private static final long ACCESS_TTL_SECONDS = 15L * 60; // matches application.yml

    private final UserRepository       users;
    private final AccountRepository    accounts;
    private final PasswordEncoder      encoder;
    private final JwtService           jwt;
    private final AuthenticationManager authManager;

    private final SecureRandom random = new SecureRandom();

    @Transactional
    public AuthResponse register(RegisterRequest req) {
        if (users.existsByEmail(req.email())) {
            throw BusinessException.conflict("EMAIL_TAKEN", "An account with that email already exists");
        }

        User user = User.builder()
                .email(req.email().toLowerCase().trim())
                .passwordHash(encoder.encode(req.password()))
                .fullName(req.fullName().trim())
                .role(Role.USER)
                .build();
        user = users.save(user);

        // Provision a default checking account with $1000.00 seed for demo purposes
        Account checking = Account.builder()
                .user(user)
                .accountNumber(generateAccountNumber())
                .accountType(Account.Type.CHECKING)
                .balanceMinor(100_000L)
                .currency("USD")
                .build();
        accounts.save(checking);

        return tokenize(user);
    }

    public AuthResponse login(LoginRequest req) {
        authManager.authenticate(
                new UsernamePasswordAuthenticationToken(req.email().toLowerCase().trim(), req.password())
        );
        User user = users.findByEmail(req.email().toLowerCase().trim())
                .orElseThrow(() -> BusinessException.notFound("User"));
        return tokenize(user);
    }

    public AuthResponse refresh(RefreshRequest req) {
        String email = jwt.extractUsername(req.refreshToken());
        User user = users.findByEmail(email)
                .orElseThrow(() -> BusinessException.forbidden("Invalid refresh token"));
        if (!jwt.isValidRefreshToken(req.refreshToken(), user)) {
            throw BusinessException.forbidden("Invalid refresh token");
        }
        return tokenize(user);
    }

    // -------- helpers --------

    private AuthResponse tokenize(User user) {
        String access  = jwt.generateAccessToken(user);
        String refresh = jwt.generateRefreshToken(user);
        return AuthResponse.of(access, refresh, ACCESS_TTL_SECONDS);
    }

    private String generateAccountNumber() {
        // 16-digit numeric, prefixed with VL for human readability in logs
        StringBuilder sb = new StringBuilder("VL");
        for (int i = 0; i < 14; i++) sb.append(random.nextInt(10));
        return sb.toString();
    }
}
