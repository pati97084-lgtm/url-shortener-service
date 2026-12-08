package io.github.pati97084.shortener.link;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class UtmBuilderTest {

    @Test
    void appendsParametersInConventionalOrder() {
        UtmParameters utm = new UtmParameters("newsletter", "email", "spring sale", null, null);

        assertThat(UtmBuilder.apply("https://example.com/sale", utm))
                .isEqualTo("https://example.com/sale?utm_source=newsletter&utm_medium=email&utm_campaign=spring+sale");
    }

    @Test
    void keepsExistingQueryAndFragment() {
        UtmParameters utm = new UtmParameters("x", null, null, null, null);

        assertThat(UtmBuilder.apply("https://example.com/p?id=7#reviews", utm))
                .isEqualTo("https://example.com/p?id=7&utm_source=x#reviews");
    }

    @Test
    void replacesExistingUtmValuesThatAreGivenAgain() {
        UtmParameters utm = new UtmParameters("new", null, null, null, null);

        assertThat(UtmBuilder.apply("https://example.com/?utm_source=old&ref=a&utm_medium=social", utm))
                .isEqualTo("https://example.com/?ref=a&utm_medium=social&utm_source=new");
    }

    @Test
    void encodesSpecialCharacters() {
        UtmParameters utm = new UtmParameters(null, null, "black/friday & more", null, "50% off");

        assertThat(UtmBuilder.apply("https://example.com", utm))
                .isEqualTo("https://example.com?utm_campaign=black%2Ffriday+%26+more&utm_content=50%25+off");
    }

    @Test
    void leavesUrlAloneWithoutParameters() {
        assertThat(UtmBuilder.apply("https://example.com/a?b=c", null)).isEqualTo("https://example.com/a?b=c");
        assertThat(UtmBuilder.apply("https://example.com/a", new UtmParameters(" ", "", null, null, null)))
                .isEqualTo("https://example.com/a");
    }
}
