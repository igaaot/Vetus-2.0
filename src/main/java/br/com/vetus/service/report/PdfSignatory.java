package br.com.vetus.service.report;

public record PdfSignatory(String label, String name, String role) {
    public PdfSignatory {
        label = sanitize(label, "Assinatura");
        name = sanitize(name, "--");
        role = sanitize(role, "--");
    }

    private static String sanitize(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value.trim();
    }
}
