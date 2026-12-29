package com.saudefacil.application.service.user;

import java.util.LinkedHashMap;
import java.util.Map;

/** Builds one record of the data export, keeping field order and empty values. */
final class ExportRowUtils {

    private ExportRowUtils() {
    }

    static Map<String, Object> row(Object... namesAndValues) {
        Map<String, Object> row = new LinkedHashMap<>();
        for (int i = 0; i < namesAndValues.length; i += 2) {
            row.put((String) namesAndValues[i], namesAndValues[i + 1]);
        }
        return row;
    }
}
