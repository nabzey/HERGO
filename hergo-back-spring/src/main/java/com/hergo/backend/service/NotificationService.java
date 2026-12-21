package com.hergo.backend.service;

import com.hergo.backend.dto.response.NotificationResponse;
import com.hergo.backend.entity.Notification;
import com.hergo.backend.entity.User;
import com.hergo.backend.entity.enums.NotificationType;
import com.hergo.backend.exception.ResourceNotFoundException;
import com.hergo.backend.mapper.DtoMapper;
import com.hergo.backend.repository.NotificationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final DtoMapper mapper;

    @Transactional(readOnly = true)
    public List<NotificationResponse> getAllForUser(Long userId) {
        return notificationRepository.findByUserIdOrderByCreatedAtDesc(userId).stream()
            .map(mapper::toNotification).toList();
    }

    @Transactional(readOnly = true)
    public NotificationResponse getById(Long id, Long userId) {
        return mapper.toNotification(findOwned(id, userId));
    }

    public void createReservationNotification(User user, String message) {
        create(user, message, NotificationType.RESERVATION);
    }

    public void createSystemNotification(User user, String message) {
        create(user, message, NotificationType.SYSTEM);
    }

    public void createPaymentNotification(User user, String message) {
        create(user, message, NotificationType.PAIEMENT);
    }

    private void create(User user, String message, NotificationType type) {
        notificationRepository.save(Notification.builder().user(user).message(message).type(type).build());
    }

    @Transactional
    public NotificationResponse markAsRead(Long id, Long userId) {
        Notification n = findOwned(id, userId);
        n.setLu(true);
        return mapper.toNotification(notificationRepository.save(n));
    }

    @Transactional
    public void markAllAsRead(Long userId) {
        List<Notification> notifications = notificationRepository.findByUserIdAndLuFalse(userId);
        notifications.forEach(n -> n.setLu(true));
        notificationRepository.saveAll(notifications);
    }

    @Transactional
    public void delete(Long id, Long userId) {
        notificationRepository.delete(findOwned(id, userId));
    }

    @Transactional
    public void deleteAll(Long userId) {
        notificationRepository.deleteByUserId(userId);
    }

    /** Une notification d'un autre utilisateur est traitée comme inexistante (pas de fuite d'information). */
    private Notification findOwned(Long id, Long userId) {
        Notification n = notificationRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Notification non trouvée."));
        if (!n.getUser().getId().equals(userId)) {
            throw new ResourceNotFoundException("Notification non trouvée.");
        }
        return n;
    }
}
