package br.com.vetus.util;

import javafx.scene.control.TextField;

import java.util.function.Function;

public final class FormMaskUtil {
    private FormMaskUtil() {
    }

    public static void applyCpfMask(TextField field) {
        applyMask(field, 11, FormMaskUtil::formatCpf);
    }

    public static void applyBrazilPhoneMask(TextField field) {
        applyMask(field, 11, FormMaskUtil::formatBrazilPhone);
    }

    public static String formatCpf(String value) {
        String digits = digitsOnly(value, 11);
        if (digits.isEmpty()) {
            return "";
        }
        if (digits.length() <= 3) {
            return digits;
        }
        if (digits.length() <= 6) {
            return digits.substring(0, 3) + "." + digits.substring(3);
        }
        if (digits.length() <= 9) {
            return digits.substring(0, 3) + "." + digits.substring(3, 6) + "." + digits.substring(6);
        }
        return digits.substring(0, 3) + "." + digits.substring(3, 6) + "." + digits.substring(6, 9) + "-" + digits.substring(9);
    }

    public static String formatBrazilPhone(String value) {
        String digits = digitsOnly(value, 11);
        if (digits.isEmpty()) {
            return "";
        }
        if (digits.length() <= 2) {
            return "(" + digits;
        }
        if (digits.length() <= 7) {
            return "(" + digits.substring(0, 2) + ") " + digits.substring(2);
        }
        return "(" + digits.substring(0, 2) + ") " + digits.substring(2, 7) + "-" + digits.substring(7);
    }

    public static String digitsOnly(String value) {
        return digitsOnly(value, Integer.MAX_VALUE);
    }

    private static String digitsOnly(String value, int maxDigits) {
        if (value == null) {
            return "";
        }
        String digits = value.replaceAll("\\D", "");
        return digits.length() > maxDigits ? digits.substring(0, maxDigits) : digits;
    }

    private static void applyMask(TextField field, int maxDigits, Function<String, String> formatter) {
        if (field == null) {
            return;
        }
        field.textProperty().addListener((obs, oldValue, newValue) -> {
            String digits = digitsOnly(newValue, maxDigits);
            String formatted = formatter.apply(digits);
            if (!formatted.equals(newValue)) {
                field.setText(formatted);
                field.positionCaret(formatted.length());
            }
        });
    }
}
