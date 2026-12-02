package com.fixloop.dto;

import java.time.LocalDateTime;

public record NotificationResponse(Long id, String message, LocalDateTime sentAt, boolean read) {
}
