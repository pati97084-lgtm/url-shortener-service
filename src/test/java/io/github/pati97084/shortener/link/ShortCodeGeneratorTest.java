package io.github.pati97084.shortener.link;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

class ShortCodeGeneratorTest {

    private final ShortCodeGenerator generator = new ShortCodeGenerator();

    @Test
    void generatesBase62CodesOfTheRequestedLength() {
        String code = generator.randomCode(7);

        assertThat(code).hasSize(7).matches("[0-9A-Za-z]{7}");
    }

    @Test
    void codesAreEffectivelyUnique() {
        Set<String> codes = new HashSet<>();
        for (int i = 0; i < 10_000; i++) {
            codes.add(generator.randomCode(7));
        }

        assertThat(codes).hasSize(10_000);
    }

    @Test
    void rejectsUnreasonableLengths() {
        assertThatThrownBy(() -> generator.randomCode(2)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> generator.randomCode(33)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void validatesAliases() {
        assertThat(ShortCodeGenerator.isValidAlias("spring-sale_2027")).isTrue();
        assertThat(ShortCodeGenerator.isValidAlias("ab")).isFalse();
        assertThat(ShortCodeGenerator.isValidAlias("has space")).isFalse();
        assertThat(ShortCodeGenerator.isValidAlias("slash/path")).isFalse();
        assertThat(ShortCodeGenerator.isValidAlias("x".repeat(33))).isFalse();
        assertThat(ShortCodeGenerator.isValidAlias(null)).isFalse();
    }
}
