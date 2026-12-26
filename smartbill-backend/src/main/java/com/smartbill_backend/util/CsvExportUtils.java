
package com.smartbill_backend.util;

import java.util.List;
import java.util.stream.Collectors;

public final class CsvExportUtils {

    private CsvExportUtils() {
    }

    public static String export(List<String> headers,
                                List<List<String>> rows) {

        StringBuilder csv = new StringBuilder();

        csv.append(createRow(headers));

        if (rows != null) {
            for (List<String> row : rows) {
                csv.append(createRow(row));
            }
        }

        return csv.toString();
    }

    private static String createRow(List<String> values) {

        if (values == null) {
            return "\n";
        }

        return values.stream()
                .map(CsvExportUtils::escape)
                .collect(Collectors.joining(","))
                + "\n";
    }

    private static String escape(String value) {

        if (value == null) {
            return "";
        }

        String escaped = value.replace("\"", "\"\"");

        if (escaped.contains(",") ||
                escaped.contains("\"") ||
                escaped.contains("\n") ||
                escaped.contains("\r")) {

            return "\"" + escaped + "\"";
        }

        return escaped;
    }
}
