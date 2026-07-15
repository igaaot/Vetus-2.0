package br.com.vetus.service.report;

public record PdfMetric(String label, String value) {
    public PdfMetric {
        label = sanitize(label);
        value = sanitize(value);
    }

    private static String sanitize(String text) {
        return text == null || text.isBlank() ? "--" : text.trim();
    }
}
