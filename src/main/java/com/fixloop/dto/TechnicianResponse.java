package com.fixloop.dto;

public record TechnicianResponse(
        Long userId, String name, String email, String skills,
        Double rating, Integer ratingCount, boolean blocked) {
}
