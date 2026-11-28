package com.example.securetask.auth;

import com.example.securetask.common.ConflictException;
import com.example.securetask.config.JwtProperties;
import com.example.securetask.metrics.SecurityMetrics;
import com.example.securetask.user.AppUser;
import com.example.securetask.user.Role;
import com.example.securetask.user.UserRepository;
import com.example.securetask.user.UserResponse;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);

    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final JwtEncoder jwtEncoder;
    private final JwtProperties jwtProperties;
    private final LoginAttemptService loginAttempts;
    private final SecurityMetrics metrics;
    private final Clock clock;
    // Hash factice : permet de faire un calcul BCrypt même si l'utilisateur n'existe pas,
    // pour que le temps de réponse ne révèle pas quels noms d'utilisateur existent.
    private final String dummyHash;

    public AuthService(UserRepository users, PasswordEncoder passwordEncoder, JwtEncoder jwtEncoder,
                       JwtProperties jwtProperties, LoginAttemptService loginAttempts,
                       SecurityMetrics metrics, Clock clock) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.jwtEncoder = jwtEncoder;
        this.jwtProperties = jwtProperties;
        this.loginAttempts = loginAttempts;
        this.metrics = metrics;
        this.clock = clock;
        this.dummyHash = passwordEncoder.encode("dummy-password-for-timing");
    }

    @Transactional
    public UserResponse register(RegisterRequest request) {
        if (users.existsByUsernameIgnoreCase(request.username())) {
            throw new ConflictException("Ce nom d'utilisateur est déjà pris");
        }
        if (users.existsByEmailIgnoreCase(request.email())) {
            throw new ConflictException("Cet email est déjà utilisé");
        }
        AppUser user = users.save(new AppUser(request.username(), request.email().toLowerCase(),
                passwordEncoder.encode(request.password()), Role.USER));
        metrics.registration();
        log.info("Nouvel utilisateur inscrit : {}", user.getUsername());
        return UserResponse.from(user);
    }

    @Transactional(readOnly = true)
    public TokenResponse login(LoginRequest request) {
        try {
            loginAttempts.checkNotLocked(request.username());
        } catch (TooManyAttemptsException e) {
            metrics.login("locked");
            throw e;
        }

        AppUser user = users.findByUsernameIgnoreCase(request.username()).orElse(null);
        String hash = user != null ? user.getPasswordHash() : dummyHash;
        boolean passwordOk = passwordEncoder.matches(request.password(), hash);

        if (user == null || !passwordOk) {
            metrics.login("failure");
            if (loginAttempts.recordFailure(request.username())) {
                metrics.lockout();
                log.warn("Compte '{}' bloqué temporairement après plusieurs échecs de connexion", request.username());
            }
            // Message volontairement générique : ne révèle pas si c'est le nom ou le mot de passe qui est faux
            throw new BadCredentialsException("Identifiants invalides");
        }

        loginAttempts.recordSuccess(request.username());
        metrics.login("success");
        return issueToken(user);
    }

    private TokenResponse issueToken(AppUser user) {
        Instant now = clock.instant();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(jwtProperties.issuer())
                .subject(user.getUsername())
                .issuedAt(now)
                .expiresAt(now.plus(jwtProperties.validity()))
                .claim("roles", List.of(user.getRole().name()))
                .build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        String token = jwtEncoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
        return new TokenResponse(token, "Bearer", jwtProperties.validity().toSeconds());
    }
}
