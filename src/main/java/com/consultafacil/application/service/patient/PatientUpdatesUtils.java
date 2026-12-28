package com.consultafacil.application.service.patient;

import com.consultafacil.core.exception.BadRequestException;
import com.consultafacil.domain.enums.Gender;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Map;
import java.util.Optional;

/** Reads typed values out of the free-form body of a patient profile update. */
final class PatientUpdatesUtils {

    private PatientUpdatesUtils() {
    }

    static Optional<String> text(Map<String, Object> updates, String key) {
        Object value = updates.get(key);
        if (value != null && !(value instanceof String)) {
            throw new BadRequestException(key + " must be a text value");
        }
        return Optional.ofNullable((String) value).filter(content -> !content.isBlank());
    }

    static LocalDate date(String value) {
        try {
            return LocalDate.parse(value.length() > 10 ? value.substring(0, 10) : value);
        } catch (DateTimeParseException e) {
            throw new BadRequestException("birthDate must be a date (yyyy-MM-dd)");
        }
    }

    static Gender gender(String value) {
        try {
            return Gender.valueOf(value);
        } catch (IllegalArgumentException e) {
            throw new BadRequestException("gender must be MALE, FEMALE or OTHER");
        }
    }
}
