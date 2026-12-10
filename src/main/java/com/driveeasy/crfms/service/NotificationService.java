package com.driveeasy.crfms.service;

import com.driveeasy.crfms.entity.Notification;
import com.driveeasy.crfms.entity.User;
import com.driveeasy.crfms.repository.NotificationRepository;
import com.driveeasy.crfms.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;

    public NotificationService(NotificationRepository notificationRepository, UserRepository userRepository) {
        this.notificationRepository = notificationRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public void notifyUser(User recipient, String title, String message, String type, Long relatedBookingId) {
        if (recipient == null) return;
        Notification n = new Notification();
        n.setRecipient(recipient);
        n.setTitle(title);
        n.setMessage(message);
        n.setType(type);
        n.setRelatedBookingId(relatedBookingId);
        n.setRead(false);
        notificationRepository.save(n);
    }

    @Transactional
    public void notifyRole(User.Role role, String title, String message, String type, Long relatedBookingId) {
        List<User> recipients = userRepository.findActiveByRole(role);
        for (User recipient : recipients) {
            notifyUser(recipient, title, message, type, relatedBookingId);
        }
    }

    public List<Notification> getUserNotifications(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalArgumentException("User not found."));
        return notificationRepository.findByRecipientIdOrderByCreatedAtDesc(user.getId());
    }

    public long getUnreadCount(String email) {
        return userRepository.findByEmail(email)
                .map(u -> notificationRepository.countByRecipientIdAndIsReadFalse(u.getId()))
                .orElse(0L);
    }

    @Transactional
    public void markAsRead(Long notificationId, String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalArgumentException("User not found."));
        Notification n = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new IllegalArgumentException("Notification not found."));
        if (!n.getRecipient().getId().equals(user.getId())) {
            throw new IllegalArgumentException("Unauthorized notification access.");
        }
        n.setRead(true);
        notificationRepository.save(n);
    }

    @Transactional
    public void markAllAsRead(String email) {
        List<Notification> list = getUserNotifications(email);
        for (Notification n : list) {
            if (!n.isRead()) {
                n.setRead(true);
            }
        }
        notificationRepository.saveAll(list);
    }
}
