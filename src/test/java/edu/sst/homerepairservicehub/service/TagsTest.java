package edu.sst.homerepairservicehub.service;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TagsTest {

    @Test
    void nullMeansNoTags() {
        assertThat(Tags.normalize(null)).isEmpty();
    }

    @Test
    void trimsEachTag() {
        assertThat(Tags.normalize(List.of("  plumbing ", "kitchen"))).containsExactly("plumbing", "kitchen");
    }

    @Test
    void dropsRepeatsThatDifferOnlyInCaseKeepingFirstSpellingAndOrder() {
        assertThat(Tags.normalize(List.of("tiling", "Plumbing", "plumbing", "TILING", "kitchen")))
                .containsExactly("tiling", "Plumbing", "kitchen");
    }

    @Test
    void returnsAMutableCopyNotTheInput() {
        List<String> input = List.of("plumbing");
        List<String> result = Tags.normalize(input);
        result.add("extra");
        assertThat(input).containsExactly("plumbing");
    }

    @Test
    void searchTagIsTrimmed() {
        assertThat(Tags.requireSearchTag("  north-district ")).isEqualTo("north-district");
    }

    @Test
    void blankOrMissingSearchTagIsBadRequest() {
        for (String tag : new String[] {null, "", "   "}) {
            assertThatThrownBy(() -> Tags.requireSearchTag(tag))
                    .isInstanceOf(ResponseStatusException.class)
                    .extracting(e -> ((ResponseStatusException) e).getStatusCode())
                    .isEqualTo(HttpStatus.BAD_REQUEST);
        }
    }
}
