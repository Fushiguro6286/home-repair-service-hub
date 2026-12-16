package edu.sst.homerepairservicehub.service;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** Tag rules shared by both modules. */
final class Tags {

    private Tags() {
    }

    /**
     * Trims each tag and drops repeats that differ only in case, keeping the
     * first spelling and the original order. Null means no tags.
     */
    static List<String> normalize(List<String> tags) {
        List<String> result = new ArrayList<>();
        if (tags == null) {
            return result;
        }
        Set<String> seen = new HashSet<>();
        for (String tag : tags) {
            String trimmed = tag.trim();
            if (seen.add(trimmed.toLowerCase(Locale.ROOT))) {
                result.add(trimmed);
            }
        }
        return result;
    }

    /** The search term must be a non-blank tag (400 otherwise). */
    static String requireSearchTag(String tag) {
        if (tag == null || tag.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Query parameter 'tag' must not be blank");
        }
        return tag.trim();
    }
}
