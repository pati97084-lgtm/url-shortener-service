package io.github.pati97084.shortener.click;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class CsvWriterTest {

    @Test
    void joinsValuesWithCrLf() {
        assertThat(CsvWriter.row("a", "b", null)).isEqualTo("a,b," + CsvWriter.LINE_END);
    }

    @Test
    void quotesValuesWithSeparatorsQuotesOrNewlines() {
        assertThat(CsvWriter.escape("hello, world")).isEqualTo("\"hello, world\"");
        assertThat(CsvWriter.escape("say \"hi\"")).isEqualTo("\"say \"\"hi\"\"\"");
        assertThat(CsvWriter.escape("two\nlines")).isEqualTo("\"two\nlines\"");
    }

    @Test
    void neutralisesSpreadsheetFormulas() {
        assertThat(CsvWriter.escape("=HYPERLINK(1)")).isEqualTo("'=HYPERLINK(1)");
        assertThat(CsvWriter.escape("@cmd")).isEqualTo("'@cmd");
        assertThat(CsvWriter.escape("plain.example")).isEqualTo("plain.example");
    }
}
