package edu.sst.homerepairservicehub.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * POST /api/listings. {@code ownerId} must be an existing customer profile (404 otherwise).
 * {@code tags} is optional; omitted or null means no tags.
 */
public record RepairRequestCreateRequest(
        @NotBlank @Size(max = 150) String title,
        @NotBlank @Size(max = 1000) String description,
        @Size(max = 20) List<@NotBlank @Size(max = 50) String> tags,
        @NotNull @Positive Long ownerId) {
}
