package br.com.vetus.service.report;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.Charset;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class PdfReportExporter {
    private static final Charset PDF_CHARSET = Charset.forName("windows-1252");
    private static final Charset ASCII_CHARSET = Charset.forName("US-ASCII");
    private static final float PAGE_WIDTH = 595f;
    private static final float PAGE_HEIGHT = 842f;
    private static final float MARGIN_X = 46f;
    private static final float CONTENT_WIDTH = PAGE_WIDTH - (MARGIN_X * 2f);
    private static final float FOOTER_Y = 28f;
    private static final float FIRST_PAGE_CONTENT_Y = 506f;
    private static final float NEXT_PAGE_CONTENT_Y = 730f;
    private static final float MIN_CONTENT_Y = 62f;

    public Path export(Path destino, PdfReportDocument document) {
        if (destino == null) {
            throw new IllegalArgumentException("Informe o caminho de destino para exportacao.");
        }
        if (document == null) {
            throw new IllegalArgumentException("Nenhum relatorio foi informado para exportacao.");
        }

        try {
            Path parent = destino.toAbsolutePath().getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            Files.write(destino, buildPdf(document));
            return destino;
        } catch (IOException e) {
            throw new IllegalStateException("Nao foi possivel exportar o relatorio em PDF.", e);
        }
    }

    private byte[] buildPdf(PdfReportDocument document) throws IOException {
        List<PageCanvas> pages = renderPages(document);
        List<byte[]> objects = new ArrayList<>();
        objects.add(new byte[0]);
        objects.add(ascii("1 0 obj\n<< /Type /Catalog /Pages 2 0 R >>\nendobj\n"));
        objects.add(buildPagesObject(pages.size()));
        objects.add(ascii("3 0 obj\n<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica /Encoding /WinAnsiEncoding >>\nendobj\n"));
        objects.add(ascii("4 0 obj\n<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica-Bold /Encoding /WinAnsiEncoding >>\nendobj\n"));

        int objectId = 5;
        List<Integer> pageObjectIds = new ArrayList<>();
        List<Integer> contentObjectIds = new ArrayList<>();
        for (int i = 0; i < pages.size(); i++) {
            pageObjectIds.add(objectId++);
            contentObjectIds.add(objectId++);
        }

        for (int i = 0; i < pages.size(); i++) {
            objects.add(buildPageObject(pageObjectIds.get(i), contentObjectIds.get(i)));
            objects.add(buildContentObject(contentObjectIds.get(i), pages.get(i).commands.toString()));
        }

        ByteArrayOutputStream output = new ByteArrayOutputStream();
        writeAscii(output, "%PDF-1.4\n");
        output.write(new byte[] {37, (byte) 226, (byte) 227, (byte) 207, (byte) 211, 10});

        List<Integer> offsets = new ArrayList<>();
        offsets.add(0);
        for (int i = 1; i < objects.size(); i++) {
            offsets.add(output.size());
            output.write(objects.get(i));
        }

        int xrefOffset = output.size();
        writeAscii(output, "xref\n0 " + objects.size() + "\n");
        writeAscii(output, "0000000000 65535 f \n");
        for (int i = 1; i < offsets.size(); i++) {
            writeAscii(output, String.format(Locale.US, "%010d 00000 n \n", offsets.get(i)));
        }
        writeAscii(output, "trailer\n<< /Size " + objects.size() + " /Root 1 0 R >>\n");
        writeAscii(output, "startxref\n" + xrefOffset + "\n%%EOF");
        return output.toByteArray();
    }

    private List<PageCanvas> renderPages(PdfReportDocument document) {
        List<PageCanvas> pages = new ArrayList<>();
        PageCanvas currentPage = createPage(document, pages, true);

        for (PdfSection section : document.sections()) {
            float required = 34f + Math.max(1, section.lines().size()) * 18f;
            currentPage = ensureSpace(document, pages, currentPage, required);
            drawSectionHeader(currentPage, section.title());
            currentPage.cursorY -= 8f;

            List<String> lines = section.lines().isEmpty() ? List.of("Sem registros para exibir.") : section.lines();
            for (String line : lines) {
                List<String> wrappedLines = wrapText(line, 11f, CONTENT_WIDTH - 10f);
                currentPage = ensureSpace(document, pages, currentPage, wrappedLines.size() * 15f + 6f);
                for (String wrappedLine : wrappedLines) {
                    drawText(currentPage, "/F1", 11f, 0.15f, 0.18f, 0.23f, MARGIN_X + 4f, currentPage.cursorY, wrappedLine);
                    currentPage.cursorY -= 15f;
                }
                currentPage.cursorY -= 3f;
            }
            currentPage.cursorY -= 14f;
        }

        currentPage = ensureSpace(document, pages, currentPage, 110f);
        drawSignatureBlock(currentPage, document.signatories());

        for (int i = 0; i < pages.size(); i++) {
            drawFooter(pages.get(i), document.classification(), i + 1, pages.size());
        }
        return pages;
    }

    private PageCanvas createPage(PdfReportDocument document, List<PageCanvas> pages, boolean firstPage) {
        PageCanvas page = new PageCanvas();
        page.cursorY = firstPage ? FIRST_PAGE_CONTENT_Y : NEXT_PAGE_CONTENT_Y;
        if (firstPage) {
            drawHeader(page, document);
            drawDocumentTitle(page, document);
            drawMetrics(page, document.metrics());
            page.cursorY = FIRST_PAGE_CONTENT_Y;
        } else {
            drawContinuationHeader(page, document);
        }
        pages.add(page);
        return page;
    }

    private PageCanvas ensureSpace(PdfReportDocument document, List<PageCanvas> pages, PageCanvas currentPage, float requiredHeight) {
        if (currentPage.cursorY - requiredHeight >= MIN_CONTENT_Y) {
            return currentPage;
        }
        return createPage(document, pages, false);
    }

    private void drawHeader(PageCanvas page, PdfReportDocument document) {
        fillRect(page, 32f, 738f, 531f, 76f, 0.05f, 0.25f, 0.34f);
        fillRect(page, 32f, 726f, 531f, 12f, 0.72f, 0.83f, 0.88f);

        fillAndStrokeRect(page, 46f, 752f, 54f, 42f, 0.90f, 0.96f, 0.98f, 0.90f, 0.96f, 0.98f);
        drawText(page, "/F2", 18f, 0.05f, 0.25f, 0.34f, 58f, 768f, "V");
        drawText(page, "/F2", 16f, 1f, 1f, 1f, 112f, 787f, document.institutionName());
        drawText(page, "/F1", 10f, 0.92f, 0.97f, 0.98f, 112f, 771f, document.institutionUnit());
        drawText(page, "/F1", 9f, 0.92f, 0.97f, 0.98f, 112f, 756f, "Documento institucional gerado pelo sistema Vetus");

        fillAndStrokeRect(page, 376f, 742f, 172f, 54f, 1f, 1f, 1f, 0.72f, 0.83f, 0.88f);
        drawText(page, "/F1", 8f, 0.38f, 0.45f, 0.5f, 388f, 780f, "Codigo");
        drawWrappedText(page, "/F2", 8.8f, 0.05f, 0.25f, 0.34f, 388f, 768f, 148f, document.documentCode(), 10f);
        drawText(page, "/F1", 8f, 0.38f, 0.45f, 0.5f, 388f, 754f, "Classificacao");
        drawWrappedText(page, "/F2", 8.3f, 0.05f, 0.25f, 0.34f, 388f, 742f, 148f, document.classification(), 9f);
    }

    private void drawDocumentTitle(PageCanvas page, PdfReportDocument document) {
        drawText(page, "/F2", 20f, 0.09f, 0.18f, 0.25f, MARGIN_X, 705f, document.title());
        drawText(page, "/F1", 11f, 0.38f, 0.45f, 0.5f, MARGIN_X, 687f, document.subtitle());
        strokeLine(page, MARGIN_X, 676f, PAGE_WIDTH - MARGIN_X, 676f, 0.72f, 0.83f, 0.88f);

        fillAndStrokeRect(page, 362f, 662f, 187f, 20f, 0.96f, 0.98f, 0.99f, 0.80f, 0.86f, 0.90f);
        drawText(page, "/F1", 8f, 0.38f, 0.45f, 0.5f, 372f, 668f, "Emitido em");
        drawText(page, "/F2", 8.5f, 0.09f, 0.18f, 0.25f, 432f, 668f, document.generatedAt());

        fillAndStrokeRect(page, 46f, 614f, 503f, 42f, 0.97f, 0.98f, 0.99f, 0.82f, 0.87f, 0.90f);
        drawText(page, "/F1", 8.5f, 0.38f, 0.45f, 0.5f, 58f, 641f, "Emissor");
        drawText(page, "/F2", 10.5f, 0.09f, 0.18f, 0.25f, 58f, 627f, document.issuedBy());
        drawText(page, "/F1", 8.5f, 0.38f, 0.45f, 0.5f, 312f, 641f, "Perfil");
        drawText(page, "/F2", 10.5f, 0.09f, 0.18f, 0.25f, 312f, 627f, document.issuedRole());
    }

    private void drawContinuationHeader(PageCanvas page, PdfReportDocument document) {
        fillAndStrokeRect(page, 40f, 764f, 515f, 30f, 0.97f, 0.98f, 0.99f, 0.77f, 0.84f, 0.88f);
        drawText(page, "/F2", 12f, 0.08f, 0.39f, 0.52f, 54f, 782f, document.title() + " - continuacao");
        drawText(page, "/F1", 9f, 0.35f, 0.42f, 0.48f, 320f, 782f, document.documentCode());
        drawText(page, "/F1", 9f, 0.35f, 0.42f, 0.48f, 430f, 782f, document.generatedAt());
    }

    private void drawMetrics(PageCanvas page, List<PdfMetric> metrics) {
        if (metrics.isEmpty()) {
            return;
        }

        int count = Math.min(metrics.size(), 3);
        float gap = 12f;
        float boxWidth = (CONTENT_WIDTH - (gap * (count - 1))) / count;
        float x = MARGIN_X;
        for (int i = 0; i < count; i++) {
            PdfMetric metric = metrics.get(i);
            fillAndStrokeRect(page, x, 532f, boxWidth, 50f, 0.95f, 0.98f, 0.99f, 0.77f, 0.84f, 0.88f);
            drawWrappedText(page, "/F1", 8.8f, 0.33f, 0.41f, 0.47f, x + 14f, 566f, boxWidth - 28f, metric.label(), 10f);
            drawText(page, "/F2", 17f, 0.08f, 0.39f, 0.52f, x + 14f, 545f, metric.value());
            x += boxWidth + gap;
        }
    }

    private void drawSectionHeader(PageCanvas page, String title) {
        drawText(page, "/F2", 13f, 0.08f, 0.39f, 0.52f, MARGIN_X, page.cursorY, title);
        page.cursorY -= 10f;
        strokeLine(page, MARGIN_X, page.cursorY, PAGE_WIDTH - MARGIN_X, page.cursorY, 0.77f, 0.84f, 0.88f);
        page.cursorY -= 12f;
    }

    private void drawSignatureBlock(PageCanvas page, List<PdfSignatory> signatories) {
        List<PdfSignatory> items = signatories.isEmpty()
                ? List.of(
                        new PdfSignatory("Emitido por", "--", "--"),
                        new PdfSignatory("Validacao institucional", "Coordenacao / Administracao", "Assinatura manual ou digital")
                )
                : signatories;

        drawSectionHeader(page, "Validacao e assinatura");
        page.cursorY -= 4f;

        int count = Math.min(items.size(), 2);
        float gap = 18f;
        float boxWidth = (CONTENT_WIDTH - gap) / 2f;
        for (int i = 0; i < count; i++) {
            float x = MARGIN_X + (i * (boxWidth + gap));
            PdfSignatory signatory = items.get(i);
            fillAndStrokeRect(page, x, page.cursorY - 40f, boxWidth, 54f, 0.99f, 0.99f, 1f, 0.82f, 0.87f, 0.90f);
            strokeLine(page, x + 14f, page.cursorY - 8f, x + boxWidth - 14f, page.cursorY - 8f, 0.58f, 0.66f, 0.71f);
            drawText(page, "/F2", 9.5f, 0.09f, 0.18f, 0.25f, x + 14f, page.cursorY + 4f, signatory.name());
            drawText(page, "/F1", 8.5f, 0.38f, 0.45f, 0.5f, x + 14f, page.cursorY - 20f, signatory.role());
            drawText(page, "/F1", 8.5f, 0.38f, 0.45f, 0.5f, x + 14f, page.cursorY - 34f, signatory.label());
        }

        page.cursorY -= 64f;
        drawText(page, "/F1", 8.5f, 0.38f, 0.45f, 0.5f, MARGIN_X, page.cursorY,
                "Documento gerado eletronicamente. Recomenda-se anexacao ao prontuario ou arquivo administrativo.");
        page.cursorY -= 16f;
    }

    private void drawFooter(PageCanvas page, String classification, int pageNumber, int totalPages) {
        strokeLine(page, MARGIN_X, 46f, PAGE_WIDTH - MARGIN_X, 46f, 0.84f, 0.88f, 0.9f);
        drawText(page, "/F1", 8.5f, 0.45f, 0.5f, 0.54f, MARGIN_X, FOOTER_Y, "Vetus - documento institucional | " + classification);
        drawText(page, "/F1", 8.5f, 0.45f, 0.5f, 0.54f, 468f, FOOTER_Y, "Pagina " + pageNumber + " de " + totalPages);
    }

    private List<String> wrapText(String text, float fontSize, float maxWidth) {
        String sanitized = text == null ? "" : text.trim().replace('\t', ' ');
        if (sanitized.isEmpty()) {
            return List.of("--");
        }

        int maxChars = Math.max(18, (int) (maxWidth / (fontSize * 0.52f)));
        List<String> lines = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        for (String word : sanitized.split("\\s+")) {
            if (current.length() == 0) {
                current.append(word);
                continue;
            }
            if (current.length() + 1 + word.length() <= maxChars) {
                current.append(' ').append(word);
            } else {
                lines.add(current.toString());
                current.setLength(0);
                current.append(word);
            }
        }
        if (current.length() > 0) {
            lines.add(current.toString());
        }
        return lines;
    }

    private byte[] buildPagesObject(int pageCount) {
        StringBuilder kids = new StringBuilder();
        int pageObjectId = 5;
        for (int i = 0; i < pageCount; i++) {
            kids.append(pageObjectId).append(" 0 R ");
            pageObjectId += 2;
        }
        return ascii("2 0 obj\n<< /Type /Pages /Count " + pageCount + " /Kids [" + kids + "] >>\nendobj\n");
    }

    private byte[] buildPageObject(int pageObjectId, int contentObjectId) {
        return ascii(pageObjectId + " 0 obj\n<< /Type /Page /Parent 2 0 R /MediaBox [0 0 " + PAGE_WIDTH + " " + PAGE_HEIGHT + "] "
                + "/Resources << /Font << /F1 3 0 R /F2 4 0 R >> >> /Contents " + contentObjectId + " 0 R >>\nendobj\n");
    }

    private byte[] buildContentObject(int contentObjectId, String commands) {
        byte[] contentBytes = commands.getBytes(PDF_CHARSET);
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        writeAscii(output, contentObjectId + " 0 obj\n<< /Length " + contentBytes.length + " >>\nstream\n");
        output.writeBytes(contentBytes);
        writeAscii(output, "\nendstream\nendobj\n");
        return output.toByteArray();
    }

    private byte[] ascii(String text) {
        return text.getBytes(ASCII_CHARSET);
    }

    private void writeAscii(ByteArrayOutputStream output, String text) {
        output.writeBytes(ascii(text));
    }

    private void fillRect(PageCanvas page, float x, float y, float width, float height, float r, float g, float b) {
        page.commands.append(String.format(Locale.US, "%.3f %.3f %.3f rg %.2f %.2f %.2f %.2f re f%n", r, g, b, x, y, width, height));
    }

    private void strokeRect(PageCanvas page, float x, float y, float width, float height, float r, float g, float b) {
        page.commands.append(String.format(Locale.US, "%.3f %.3f %.3f RG 1 w %.2f %.2f %.2f %.2f re S%n", r, g, b, x, y, width, height));
    }

    private void fillAndStrokeRect(PageCanvas page, float x, float y, float width, float height,
                                   float fillR, float fillG, float fillB, float strokeR, float strokeG, float strokeB) {
        page.commands.append(String.format(Locale.US,
                "%.3f %.3f %.3f rg %.3f %.3f %.3f RG 1 w %.2f %.2f %.2f %.2f re B%n",
                fillR, fillG, fillB, strokeR, strokeG, strokeB, x, y, width, height));
    }

    private void strokeLine(PageCanvas page, float x1, float y1, float x2, float y2, float r, float g, float b) {
        page.commands.append(String.format(Locale.US, "%.3f %.3f %.3f RG 0.8 w %.2f %.2f m %.2f %.2f l S%n", r, g, b, x1, y1, x2, y2));
    }

    private void drawText(PageCanvas page, String fontRef, float fontSize, float r, float g, float b, float x, float y, String text) {
        page.commands.append("BT\n");
        page.commands.append(fontRef).append(' ').append(String.format(Locale.US, "%.2f", fontSize)).append(" Tf\n");
        page.commands.append(String.format(Locale.US, "%.3f %.3f %.3f rg%n", r, g, b));
        page.commands.append(String.format(Locale.US, "1 0 0 1 %.2f %.2f Tm%n", x, y));
        page.commands.append('(').append(escape(text)).append(") Tj\n");
        page.commands.append("ET\n");
    }

    private void drawWrappedText(PageCanvas page, String fontRef, float fontSize, float r, float g, float b,
                                 float x, float y, float maxWidth, String text, float lineHeight) {
        List<String> lines = wrapText(text, fontSize, maxWidth);
        float currentY = y;
        for (String line : lines) {
            drawText(page, fontRef, fontSize, r, g, b, x, currentY, line);
            currentY -= lineHeight;
        }
    }

    private String escape(String text) {
        return text == null ? "" : text
                .replace("\\", "\\\\")
                .replace("(", "\\(")
                .replace(")", "\\)");
    }

    private static final class PageCanvas {
        private final StringBuilder commands = new StringBuilder();
        private float cursorY;
    }
}
