package com.saudefacil.core.util;

/** Checks a Brazilian CPF: 11 digits whose last two digits match the check-digit rule. */
public final class CpfValidator {

    private static final int CPF_LENGTH = 11;

    private CpfValidator() {
    }

    /** Accepts a CPF with or without mask (e.g. "529.982.247-25" or "52998224725"). */
    public static boolean isValid(String cpf) {
        if (cpf == null) {
            return false;
        }
        String digits = cpf.replaceAll("\\D", "");
        if (digits.length() != CPF_LENGTH || digits.chars().distinct().count() == 1) {
            return false;
        }
        return checkDigit(digits, 9) == digits.charAt(9) - '0'
                && checkDigit(digits, 10) == digits.charAt(10) - '0';
    }

    private static int checkDigit(String digits, int length) {
        int sum = 0;
        for (int i = 0; i < length; i++) {
            sum += (digits.charAt(i) - '0') * (length + 1 - i);
        }
        int remainder = (sum * 10) % 11;
        return remainder == 10 ? 0 : remainder;
    }
}
