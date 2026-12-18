package com.gemstock.stone;

import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Writes stones as CSV (RFC 4180). The same columns are read by the Python
 * importer and the C++ offline lookup tool.
 */
public final class CsvExporter {

    public static final List<String> HEADER = List.of(
            "code", "gem", "color", "weight_ct", "pieces", "shape", "clarity", "origin", "treatment",
            "dimensions", "certified", "cert_lab", "cert_number", "price", "cost_price", "currency", "status",
            "sold_price", "location", "notes");

    private CsvExporter() {
    }

    public static String write(List<Stone> stones) {
        StringBuilder out = new StringBuilder();
        out.append(String.join(",", HEADER)).append("\r\n");
        for (Stone s : stones) {
            out.append(Stream.of(
                    s.getCode(), s.getGemName(), s.getColor(), plain(s.getWeightCt()), String.valueOf(s.getPieces()),
                    s.getShape(), s.getClarity() == null ? null : s.getClarity().name(), s.getOrigin(),
                    s.getTreatment(), s.getDimensions(), s.isCertified() ? "yes" : "no", s.getCertLab(),
                    s.getCertNumber(), plain(s.getPrice()), plain(s.getCostPrice()), s.getSeller().getCurrency(),
                    s.getStatus().name(), plain(s.getSoldPrice()), s.getLocation(), s.getNotes())
                    .map(CsvExporter::escape)
                    .collect(Collectors.joining(",")))
                    .append("\r\n");
        }
        return out.toString();
    }

    static String escape(String value) {
        if (value == null) {
            return "";
        }
        // Guard against spreadsheet formula injection when the CSV is opened in Excel.
        String safe = !value.isEmpty() && "=+-@".indexOf(value.charAt(0)) >= 0 && !looksNumeric(value)
                ? "'" + value : value;
        if (safe.contains(",") || safe.contains("\"") || safe.contains("\n") || safe.contains("\r")) {
            return "\"" + safe.replace("\"", "\"\"") + "\"";
        }
        return safe;
    }

    private static boolean looksNumeric(String value) {
        return value.matches("^-?\\d+(\\.\\d+)?$");
    }

    private static String plain(java.math.BigDecimal value) {
        return value == null ? null : value.stripTrailingZeros().toPlainString();
    }
}
