package edu.sst.homerepairservicehub.dto;

import java.util.List;

/** What the API returns for a customer profile. Repair requests are fetched separately via /api/listings/by-owner/{id}. */
public record CustomerProfileResponse(
        Long id,
        String name,
        String email,
        String description,
        List<String> tags) {
}
