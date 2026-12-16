package edu.sst.homerepairservicehub.dto;

import java.util.List;

/** What the API returns for a repair request: the owner appears as its id and name, not as a nested entity. */
public record RepairRequestResponse(
        Long id,
        String title,
        String description,
        List<String> tags,
        Long ownerId,
        String ownerName) {
}
