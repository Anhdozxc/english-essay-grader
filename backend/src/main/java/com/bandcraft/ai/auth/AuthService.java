package com.bandcraft.ai.auth;

import com.bandcraft.ai.auth.dto.AuthResponse;
import com.bandcraft.ai.auth.dto.LoginRequest;
import com.bandcraft.ai.auth.dto.RegisterRequest;
import com.bandcraft.ai.common.exception.EmailAlreadyExistsException;
import com.bandcraft.ai.common.exception.InvalidCredentialsException;
import com.bandcraft.ai.security.JwtService;
import com.bandcraft.ai.user.FeedbackLanguage;
import com.bandcraft.ai.user.PlanType;
import com.bandcraft.ai.user.User;
import com.bandcraft.ai.user.UserRepository;
import com.bandcraft.ai.user.UserRole;
import com.bandcraft.ai.user.dto.UserProfileResponse;
import java.math.BigDecimal;
import java.util.Locale;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService
    ) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String normalizedEmail = normalizeEmail(request.email());

        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new EmailAlreadyExistsException("An account with this email already exists.");
        }

        User user = new User();
        user.setEmail(normalizedEmail);
        user.setFullName(request.fullName().trim());
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setRole(UserRole.USER);
        user.setPlanType(PlanType.FREE);
        user.setTargetBand(new BigDecimal("7.0"));
        user.setFeedbackLanguage(FeedbackLanguage.VI);
        user.setDailyCreditsUsed(0);
        user.setCreditBalance(0);
        user.setActive(true);

        User saved;
        try {
            saved = userRepository.saveAndFlush(user);
        } catch (DataIntegrityViolationException ex) {
            throw new EmailAlreadyExistsException("An account with this email already exists.");
        }

        String token = jwtService.generateAccessToken(saved);
        return AuthResponse.bearer(
                token,
                jwtService.getAccessExpirationSeconds(),
                UserProfileResponse.from(saved)
        );
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        String normalizedEmail = normalizeEmail(request.email());

        User user = userRepository.findByEmailIgnoreCase(normalizedEmail)
                .filter(User::isActive)
                .orElseThrow(() -> new InvalidCredentialsException("Invalid email or password."));

        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new InvalidCredentialsException("Invalid email or password.");
        }

        String token = jwtService.generateAccessToken(user);
        return AuthResponse.bearer(
                token,
                jwtService.getAccessExpirationSeconds(),
                UserProfileResponse.from(user)
        );
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
