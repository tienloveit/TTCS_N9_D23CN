package com.ltweb.backend.dto.request;

import jakarta.validation.constraints.NotBlank;

public record ApplyPromotionRequest(@NotBlank String promotionCode) {}
