package io.github.pati97084.shortener.click;

import java.util.Arrays;
import java.util.stream.Collectors;

/**
 * Minimal RFC 4180 CSV output. Values that spreadsheet programs would treat as
 * formulas are prefixed with an apostrophe to prevent CSV injection.
 */
public final class CsvWriter {

    static final String LINE_END = "\r\n";
    private static final String FORMULA_PREFIXES = "=+-@";

    private CsvWriter() {
    }

    public static String row(String... values) {
        return Arrays.stream(values).map(CsvWriter::escape).collect(Collectors.joining(",")) + LINE_END;
    }

    static String escape(String value) {
        if (value == null || value.isEmpty()) {
            return "";
        }
        String result = value;
        if (FORMULA_PREFIXES.indexOf(result.charAt(0)) >= 0) {
            result = "'" + result;
        }
        boolean needsQuotes = result.indexOf(',') >= 0 || result.indexOf('"') >= 0
                || result.indexOf('\n') >= 0 || result.indexOf('\r') >= 0;
        if (needsQuotes) {
            result = '"' + result.replace("\"", "\"\"") + '"';
        }
        return result;
    }
}
