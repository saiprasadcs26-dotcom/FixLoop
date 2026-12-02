package com.fixloop.dto;

public record MeResponse(
        Long id,
        String name,
        String email,
        String role,
        String skills,
        Double rating,
        Integer ratingCount) {
}
