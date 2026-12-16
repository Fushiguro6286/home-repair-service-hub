package edu.sst.homerepairservicehub.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * PATCH /api/listings/{id}: only supplied fields change. Omitted and explicit
 * {@code null} both mean "leave unchanged"; supplied text must not be blank;
 * {@code tags} replaces the list ({@code []} removes all tags). The owner cannot change.
 */
public record RepairRequestPatchRequest(
        @Pattern(regexp = DtoRules.NOT_BLANK_IF_PRESENT, message = "must not be blank") @Size(max = 150) String title,
        @Pattern(regexp = DtoRules.NOT_BLANK_IF_PRESENT, message = "must not be blank") @Size(max = 1000) String description,
        @Size(max = 20) List<@NotBlank @Size(max = 50) String> tags) {
}
