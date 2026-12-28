package com.consultafacil.application.service.whatsapp;

import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Phones are stored as typed at sign up, usually Brazilian without country code ("83999990000" or
 * "(83) 99999-0000"), while Twilio works with E.164 ("+5583999990000").
 */
public final class PhoneNumberUtils {

    private PhoneNumberUtils() {
    }

    /** Numbers with 10 or 11 digits and no "+" are read as Brazilian. */
    public static String toE164(String phone) {
        String digits = phone.replaceAll("\\D", "");
        boolean national = !phone.trim().startsWith("+") && (digits.length() == 10 || digits.length() == 11);
        return (national ? "+55" : "+") + digits;
    }

    /** Every way the same number may have been stored. */
    public static Set<String> storedForms(String phone) {
        String e164 = toE164(phone);
        Set<String> forms = new LinkedHashSet<>();
        forms.add(phone.trim());
        forms.add(e164);
        forms.add(e164.substring(1));
        if (e164.startsWith("+55") && (e164.length() == 13 || e164.length() == 14)) {
            String area = e164.substring(3, 5);
            String number = e164.substring(5);
            addNational(forms, area, number);
            // WhatsApp may omit the ninth digit of older Brazilian mobile numbers.
            if (number.length() == 8 && number.charAt(0) >= '6') {
                addNational(forms, area, "9" + number);
                forms.add("+55" + area + "9" + number);
            }
        }
        return forms;
    }

    private static void addNational(Set<String> forms, String area, String number) {
        int split = number.length() - 4;
        forms.add(area + number);
        forms.add("(" + area + ") " + number.substring(0, split) + "-" + number.substring(split));
    }
}
