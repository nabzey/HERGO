package com.hergo.backend.service;

import com.hergo.backend.dto.request.LoginRequest;
import com.hergo.backend.dto.request.RegisterRequest;
import com.hergo.backend.dto.response.AuthResponse;
import com.hergo.backend.dto.response.UserResponse;
import com.hergo.backend.entity.User;
import com.hergo.backend.entity.enums.Role;
import com.hergo.backend.exception.BusinessException;
import com.hergo.backend.exception.ResourceNotFoundException;
import com.hergo.backend.mapper.DtoMapper;
import com.hergo.backend.repository.UserRepository;
import com.hergo.backend.security.JwtUtils;
import com.hergo.backend.util.EnumParser;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
@Slf4j
public class AuthService {

    private static final SecureRandom RANDOM = new SecureRandom();

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtils jwtUtils;
    private final AuthenticationManager authenticationManager;
    private final NotificationService notificationService;
    private final MailService mailService;
    private final DtoMapper mapper;

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String email = request.getEmail().trim().toLowerCase();
        if (userRepository.existsByEmail(email)) {
            throw new BusinessException("Un compte avec cet email existe déjà.");
        }
        String firstName = request.resolvedFirstName();
        if (firstName.isBlank()) {
            throw new BusinessException("Nom requis.");
        }

        // Le rôle ADMIN ne peut jamais être choisi à l'inscription
        Role role = request.getRole() == null ? Role.VOYAGEUR : EnumParser.role(request.getRole());
        if (role == Role.ADMIN) {
            throw new BusinessException("Rôle non autorisé à l'inscription.");
        }

        User user = User.builder()
            .firstName(firstName)
            .lastName(request.resolvedLastName())
            .email(email)
            .password(passwordEncoder.encode(request.getPassword()))
            .role(role)
            .phone(request.resolvedPhone())
            .build();
        userRepository.save(user);

        notificationService.createSystemNotification(user, "Bienvenue sur HERGO ! Votre compte a été créé avec succès.");
        return tokens("Inscription réussie", user);
    }

    public AuthResponse login(LoginRequest request) {
        String email = request.getEmail().trim().toLowerCase();
        authenticationManager.authenticate(new UsernamePasswordAuthenticationToken(email, request.getPassword()));
        User user = userRepository.findByEmail(email)
            .orElseThrow(() -> new ResourceNotFoundException("Utilisateur non trouvé."));
        return tokens("Connexion réussie", user);
    }

    public AuthResponse refreshToken(String refreshToken) {
        if (!jwtUtils.validateToken(refreshToken)) {
            throw new BusinessException("Refresh token invalide ou expiré.");
        }
        String email = jwtUtils.getEmailFromToken(refreshToken);
        userRepository.findByEmail(email)
            .orElseThrow(() -> new ResourceNotFoundException("Utilisateur non trouvé."));
        return AuthResponse.builder()
            .message("Token rafraîchi")
            .token(jwtUtils.generateToken(email))
            .refreshToken(jwtUtils.generateRefreshToken(email))
            .build();
    }

    public UserResponse me(User user) {
        return mapper.toUser(user);
    }

    /** Ne révèle pas si l'email existe : la réponse est la même dans les deux cas. */
    @Transactional
    public void forgotPassword(String email) {
        userRepository.findByEmail(email.trim().toLowerCase()).ifPresent(user -> {
            String otp = String.format("%06d", RANDOM.nextInt(1_000_000));
            user.setResetOtp(passwordEncoder.encode(otp));
            user.setResetOtpExpires(LocalDateTime.now().plusMinutes(15));
            userRepository.save(user);
            mailService.sendOtp(user.getEmail(), user.getFirstName(), otp);
        });
    }

    public boolean verifyOtp(String email, String otp) {
        User user = userRepository.findByEmail(email.trim().toLowerCase())
            .orElseThrow(() -> new BusinessException("OTP invalide."));
        checkOtp(user, otp);
        return true;
    }

    @Transactional
    public void resetPassword(String email, String otp, String newPassword) {
        User user = userRepository.findByEmail(email.trim().toLowerCase())
            .orElseThrow(() -> new BusinessException("OTP invalide."));
        checkOtp(user, otp);
        user.setPassword(passwordEncoder.encode(newPassword));
        user.setResetOtp(null);
        user.setResetOtpExpires(null);
        userRepository.save(user);
    }

    private void checkOtp(User user, String otp) {
        // L'OTP est stocké haché, comme un mot de passe
        if (user.getResetOtp() == null || !passwordEncoder.matches(otp, user.getResetOtp())) {
            throw new BusinessException("OTP invalide.");
        }
        if (user.getResetOtpExpires() == null || user.getResetOtpExpires().isBefore(LocalDateTime.now())) {
            throw new BusinessException("OTP expiré.");
        }
    }

    private AuthResponse tokens(String message, User user) {
        return AuthResponse.builder()
            .message(message)
            .user(mapper.toUser(user))
            .token(jwtUtils.generateToken(user.getEmail()))
            .refreshToken(jwtUtils.generateRefreshToken(user.getEmail()))
            .build();
    }
}
