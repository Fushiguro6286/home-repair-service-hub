package edu.sst.homerepairservicehub.dto;

/** Shared validation constants for request DTOs. */
final class DtoRules {

    /**
     * For PATCH fields: null passes (meaning "unchanged"), but a supplied value
     * must contain at least one non-whitespace character.
     */
    static final String NOT_BLANK_IF_PRESENT = "(?s).*\\S.*";

    private DtoRules() {
    }
}
