package io.github.pati97084.shortener.link;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.pati97084.shortener.common.BusinessRuleException;
import java.util.Arrays;
import java.util.List;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class LinkTagsTest {

    @Test
    void tagsAreTrimmedLowerCasedDeduplicatedAndSorted() {
        assertThat(LinkService.normalizeTags(List.of(" Spring ", "spring", "email_2027", "Q1-launch")))
                .containsExactly("email_2027", "q1-launch", "spring");
    }

    @Test
    void blankAndMissingTagsAreIgnored() {
        assertThat(LinkService.normalizeTags(null)).isEmpty();
        assertThat(LinkService.normalizeTags(Arrays.asList("", "  ", null, "ok"))).containsExactly("ok");
    }

    @ParameterizedTest
    @ValueSource(strings = {"has space", "-leading-dash", "emoji❤", "semi;colon"})
    void rejectsTagsOutsideTheAllowedAlphabet(String tag) {
        assertThatThrownBy(() -> LinkService.normalizeTags(List.of(tag)))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageStartingWith("Invalid tag");
    }

    @Test
    void tagsAreLimitedInLength() {
        assertThat(LinkService.normalizeTags(List.of("a".repeat(40)))).hasSize(1);
        assertThatThrownBy(() -> LinkService.normalizeTags(List.of("a".repeat(41))))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void aLinkCanHaveAtMostTenTags() {
        List<String> ten = IntStream.rangeClosed(1, 10).mapToObj(i -> "tag" + i).toList();
        List<String> eleven = IntStream.rangeClosed(1, 11).mapToObj(i -> "tag" + i).toList();

        assertThat(LinkService.normalizeTags(ten)).hasSize(10);
        assertThatThrownBy(() -> LinkService.normalizeTags(eleven))
                .hasMessage("A link can have at most 10 tags");
    }
}
