package com.fixloop.service;

import com.fixloop.dto.NotificationResponse;
import com.fixloop.entity.Notification;
import com.fixloop.entity.Role;
import com.fixloop.repository.NotificationRepository;
import com.fixloop.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class NotificationService {

    private final NotificationRepository notifications;
    private final UserRepository users;

    @Transactional
    public void send(Long userId, String message) {
        save(userId, message, null);
    }

    /** Sends the alert only if one with the same key was never sent before. */
    @Transactional
    public void notifyOnce(Long userId, String message, String key) {
        if (!notifications.existsByDedupeKey(key)) {
            save(userId, message, key);
        }
    }

    @Transactional
    public void notifyAdmins(String message) {
        users.findByRole(Role.ADMIN).forEach(a -> save(a.getId(), message, null));
    }

    @Transactional(readOnly = true)
    public List<NotificationResponse> list(Long userId) {
        return notifications.findTop50ByUserIdOrderByIdDesc(userId).stream()
                .map(n -> new NotificationResponse(n.getId(), n.getMessage(), n.getSentAt(), n.isReadFlag()))
                .toList();
    }

    @Transactional
    public void markAllRead(Long userId) {
        notifications.markAllRead(userId);
    }

    private void save(Long userId, String message, String key) {
        Notification n = new Notification();
        n.setUser(users.getReferenceById(userId));
        n.setMessage(message.length() > 255 ? message.substring(0, 255) : message);
        n.setDedupeKey(key);
        notifications.save(n);
    }
}
