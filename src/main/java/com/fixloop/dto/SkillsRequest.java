package com.fixloop.dto;

import jakarta.validation.constraints.Size;

public record SkillsRequest(@Size(max = 255) String skills) {
}
