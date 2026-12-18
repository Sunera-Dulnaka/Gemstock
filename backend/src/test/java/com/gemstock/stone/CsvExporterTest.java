package com.gemstock.stone;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class CsvExporterTest {

    @Test
    void escapesCommasQuotesAndNewlines() {
        assertThat(CsvExporter.escape("a,b")).isEqualTo("\"a,b\"");
        assertThat(CsvExporter.escape("say \"hi\"")).isEqualTo("\"say \"\"hi\"\"\"");
        assertThat(CsvExporter.escape("line1\nline2")).isEqualTo("\"line1\nline2\"");
        assertThat(CsvExporter.escape(null)).isEmpty();
    }

    @Test
    void neutralisesSpreadsheetFormulas() {
        assertThat(CsvExporter.escape("=HYPERLINK(\"x\")")).startsWith("\"'=");
        assertThat(CsvExporter.escape("-12.5")).isEqualTo("-12.5");
    }
}
