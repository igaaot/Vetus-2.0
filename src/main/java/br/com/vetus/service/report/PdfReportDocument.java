package br.com.vetus.service.report;

import java.util.List;

public record PdfReportDocument(
        String institutionName,
        String institutionUnit,
        String title,
        String subtitle,
        String documentCode,
        String classification,
        String generatedAt,
        String issuedBy,
        String issuedRole,
        List<PdfMetric> metrics,
        List<PdfSection> sections,
        List<PdfSignatory> signatories
) {
    public PdfReportDocument {
        institutionName = sanitize(institutionName, "Vetus");
        institutionUnit = sanitize(institutionUnit, "Gestao institucional");
        title = sanitize(title, "Relatorio");
        subtitle = sanitize(subtitle, "");
        documentCode = sanitize(documentCode, "DOC-0000");
        classification = sanitize(classification, "Uso interno");
        generatedAt = sanitize(generatedAt, "--");
        issuedBy = sanitize(issuedBy, "--");
        issuedRole = sanitize(issuedRole, "--");
        metrics = metrics == null ? List.of() : List.copyOf(metrics);
        sections = sections == null ? List.of() : List.copyOf(sections);
        signatories = signatories == null ? List.of() : List.copyOf(signatories);
    }

    private static String sanitize(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value.trim();
    }
}
