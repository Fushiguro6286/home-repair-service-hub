package edu.sst.homerepairservicehub.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * PUT /api/listings/{id}: the full editable state of a repair request.
 * There is no {@code ownerId}: a request always stays with the customer who
 * raised it, which is why this DTO differs from the create DTO.
 */
public record RepairRequestReplaceRequest(
        @NotBlank @Size(max = 150) String title,
        @NotBlank @Size(max = 1000) String description,
        @NotNull @Size(max = 20) List<@NotBlank @Size(max = 50) String> tags) {
}
