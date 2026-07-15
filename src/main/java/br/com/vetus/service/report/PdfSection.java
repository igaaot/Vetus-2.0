package br.com.vetus.service.report;

import java.util.List;

public record PdfSection(String title, List<String> lines) {
    public PdfSection {
        title = title == null || title.isBlank() ? "Secao" : title.trim();
        lines = lines == null ? List.of() : lines.stream()
                .filter(line -> line != null && !line.isBlank())
                .map(String::trim)
                .toList();
    }
}
