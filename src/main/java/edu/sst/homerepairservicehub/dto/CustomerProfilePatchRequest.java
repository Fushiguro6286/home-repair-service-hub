package edu.sst.homerepairservicehub.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * PATCH /api/profiles/{id}: only supplied fields change.
 * <ul>
 *   <li>An omitted field and an explicit {@code null} both mean "leave unchanged".
 *       name, email and description are required, so null can never clear them.</li>
 *   <li>A supplied text field must not be blank (400).</li>
 *   <li>{@code tags} replaces the whole list when supplied; {@code []} removes all tags.</li>
 * </ul>
 */
public record CustomerProfilePatchRequest(
        @Pattern(regexp = DtoRules.NOT_BLANK_IF_PRESENT, message = "must not be blank") @Size(max = 100) String name,
        @Pattern(regexp = DtoRules.NOT_BLANK_IF_PRESENT, message = "must not be blank") @Email @Size(max = 254) String email,
        @Pattern(regexp = DtoRules.NOT_BLANK_IF_PRESENT, message = "must not be blank") @Size(max = 500) String description,
        @Size(max = 20) List<@NotBlank @Size(max = 50) String> tags) {
}
