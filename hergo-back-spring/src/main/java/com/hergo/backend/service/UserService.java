package com.hergo.backend.service;

import com.hergo.backend.dto.request.UpdatePasswordRequest;
import com.hergo.backend.dto.request.UpdateProfileRequest;
import com.hergo.backend.dto.request.UpdateUserRequest;
import com.hergo.backend.dto.response.UserResponse;
import com.hergo.backend.entity.User;
import com.hergo.backend.exception.BusinessException;
import com.hergo.backend.exception.ResourceNotFoundException;
import com.hergo.backend.mapper.DtoMapper;
import com.hergo.backend.repository.UserRepository;
import com.hergo.backend.util.EnumParser;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final FileStorageService fileStorageService;
    private final NotificationService notificationService;
    private final DtoMapper mapper;

    @Transactional
    public UserResponse updateProfile(User user, UpdateProfileRequest req) {
        if (req.email() != null) {
            String email = req.email().trim().toLowerCase();
            if (!email.equals(user.getEmail()) && userRepository.existsByEmail(email)) {
                throw new BusinessException("Cet email est déjà utilisé.");
            }
            user.setEmail(email);
        }
        if (req.firstName() != null) user.setFirstName(req.firstName().trim());
        if (req.lastName() != null) user.setLastName(req.lastName().trim());
        if (req.phone() != null) user.setPhone(req.phone().trim());
        if (req.avatar() != null) user.setAvatar(req.avatar().trim());
        if (req.ville() != null) user.setVille(req.ville().trim());
        if (req.pays() != null) user.setPays(req.pays().trim());
        if (req.bio() != null) user.setBio(req.bio().trim());
        return mapper.toUser(userRepository.save(user));
    }

    @Transactional
    public void updatePassword(User user, UpdatePasswordRequest req) {
        if (!passwordEncoder.matches(req.currentPassword(), user.getPassword())) {
            throw new BusinessException("Mot de passe actuel incorrect.");
        }
        user.setPassword(passwordEncoder.encode(req.newPassword()));
        userRepository.save(user);
    }

    @Transactional
    public String uploadAvatar(User user, MultipartFile file) {
        String url = fileStorageService.storeImage(file, "avatars");
        user.setAvatar(url);
        userRepository.save(user);
        return url;
    }

    // --- Administration (EF-11) ---

    @Transactional(readOnly = true)
    public List<UserResponse> getAll() {
        return userRepository.findAll().stream().map(mapper::toUser).toList();
    }

    @Transactional(readOnly = true)
    public UserResponse getById(Long id) {
        return mapper.toUser(find(id));
    }

    @Transactional
    public UserResponse updateByAdmin(Long id, UpdateUserRequest req, User admin) {
        User user = find(id);
        if (user.getId().equals(admin.getId())) {
            throw new BusinessException("Vous ne pouvez pas modifier votre propre rôle ou statut.");
        }
        if (req.role() != null) user.setRole(EnumParser.role(req.role()));
        if (req.status() != null) {
            user.setStatus(EnumParser.userStatus(req.status()));
            notificationService.createSystemNotification(user,
                "Le statut de votre compte est passé à " + user.getStatus().name() + ".");
        }
        return mapper.toUser(userRepository.save(user));
    }

    @Transactional
    public void deleteByAdmin(Long id, User admin) {
        User user = find(id);
        if (user.getId().equals(admin.getId())) {
            throw new BusinessException("Vous ne pouvez pas supprimer votre propre compte administrateur.");
        }
        userRepository.delete(user);
    }

    private User find(Long id) {
        return userRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Utilisateur non trouvé."));
    }
}
