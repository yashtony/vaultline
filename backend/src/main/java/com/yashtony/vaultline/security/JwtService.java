package com.yashtony.vaultline.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.time.Duration;
import java.util.Date;
import java.util.Map;
import java.util.function.Function;

/**
 * Produces and validates JSON Web Tokens for authenticated API access.
 *
 * Two token kinds are issued:
 *   - access  (short-lived, sent on every API call)
 *   - refresh (long-lived, used only to mint a new access token)
 */
@Service
@RequiredArgsConstructor
public class JwtService {

    private static final String CLAIM_TOKEN_TYPE = "typ";
    private static final String TYPE_ACCESS  = "access";
    private static final String TYPE_REFRESH = "refresh";

    @Value("${vaultline.security.jwt.secret}")
    private String secret;

    @Value("${vaultline.security.jwt.access-token-ttl-minutes}")
    private long accessTtlMinutes;

    @Value("${vaultline.security.jwt.refresh-token-ttl-days}")
    private long refreshTtlDays;

    public String generateAccessToken(UserDetails user) {
        return build(user, Duration.ofMinutes(accessTtlMinutes), TYPE_ACCESS);
    }

    public String generateRefreshToken(UserDetails user) {
        return build(user, Duration.ofDays(refreshTtlDays), TYPE_REFRESH);
    }

    public String extractUsername(String token) {
        return extractClaim(token, Claims::getSubject);
    }

    public boolean isValidAccessToken(String token, UserDetails user) {
        return TYPE_ACCESS.equals(extractClaim(token, c -> c.get(CLAIM_TOKEN_TYPE, String.class)))
                && isValid(token, user);
    }

    public boolean isValidRefreshToken(String token, UserDetails user) {
        return TYPE_REFRESH.equals(extractClaim(token, c -> c.get(CLAIM_TOKEN_TYPE, String.class)))
                && isValid(token, user);
    }

    // ----------- internals -----------

    private String build(UserDetails user, Duration ttl, String typ) {
        Date now = new Date();
        return Jwts.builder()
                .claims(Map.of(CLAIM_TOKEN_TYPE, typ))
                .subject(user.getUsername())
                .issuedAt(now)
                .expiration(new Date(now.getTime() + ttl.toMillis()))
                .signWith(signingKey())
                .compact();
    }

    private boolean isValid(String token, UserDetails user) {
        try {
            String subject = extractUsername(token);
            return subject.equals(user.getUsername()) && !isExpired(token);
        } catch (Exception e) {
            return false;
        }
    }

    private boolean isExpired(String token) {
        return extractClaim(token, Claims::getExpiration).before(new Date());
    }

    private <T> T extractClaim(String token, Function<Claims, T> resolver) {
        Claims claims = Jwts.parser()
                .verifyWith(signingKey())
                .build()
                .parseSignedClaims(token)
                .getPayload();
        return resolver.apply(claims);
    }

    private SecretKey signingKey() {
        return Keys.hmacShaKeyFor(Decoders.BASE64.decode(secret));
    }
}
