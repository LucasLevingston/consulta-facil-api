package com.saudefacil.core.seeder;

import com.github.javafaker.Faker;
import com.saudefacil.core.util.CpfValidator;

public final class CpfGeneratorUtils {

    private CpfGeneratorUtils() {
    }

    /** Random CPF with valid check digits, so it passes registration validation. */
    public static String generateFakeCPF(Faker faker) {
        String cpf;
        do {
            cpf = withCheckDigits(randomBase(faker));
        } while (!CpfValidator.isValid(cpf));
        return cpf;
    }

    private static String randomBase(Faker faker) {
        StringBuilder base = new StringBuilder();
        for (int i = 0; i < 9; i++) base.append(faker.random().nextInt(0, 9));
        return base.toString();
    }

    /** Appends the two check digits to a 9-digit base, e.g. "100000001" -> "10000000108". */
    public static String withCheckDigits(String base) {
        int first = checkDigit(base, 9);
        return base + first + checkDigit(base + first, 10);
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
