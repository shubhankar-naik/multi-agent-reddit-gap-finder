package com.gapfinder.service;

import com.gapfinder.model.ProductIdea;
import com.gapfinder.model.SessionEntity;
import com.lowagie.text.*;
import com.lowagie.text.pdf.*;
import org.springframework.stereotype.Service;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
public class PdfExportService {

    // ── Palette matching the light UI ──────────────────────
    private static final Color WHITE       = new Color(255, 255, 255);
    private static final Color BG_PAGE     = new Color(247, 246, 243); // --bg2
    private static final Color BG_CARD     = new Color(255, 255, 255); // --card
    private static final Color BG_EVIDENCE = new Color(247, 246, 243); // --bg2
    private static final Color BORDER      = new Color(220, 220, 216); // border
    private static final Color TEXT        = new Color(26,  26,  26);  // --text
    private static final Color TEXT2       = new Color(102, 102, 102); // --text2
    private static final Color TEXT3       = new Color(160, 160, 160); // --text3

    // Rank accent colours (matches rank-1/2/3 border-top in CSS)
    private static final Color RANK1_COLOR = new Color(29,  158, 117); // #1D9E75 green
    private static final Color RANK2_COLOR = new Color(55,  138, 221); // #378ADD blue
    private static final Color RANK3_COLOR = new Color(186, 117, 23);  // #BA7517 amber

    // Difficulty colours
    private static final Color DIFF_EASY   = new Color(29,  158, 117); // green
    private static final Color DIFF_MEDIUM = new Color(186, 117, 23);  // amber
    private static final Color DIFF_HARD   = new Color(163, 45,  45);  // red

    public byte[] exportSession(SessionEntity session, List<ProductIdea> ideas) throws Exception {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();

        Document doc = new Document(PageSize.A4, 48, 48, 52, 52);
        PdfWriter writer = PdfWriter.getInstance(doc, baos);
        doc.open();

        // ── Page background ─────────────────────────────────
        PdfContentByte canvas = writer.getDirectContentUnder();
        canvas.setColorFill(BG_PAGE);
        canvas.rectangle(0, 0, PageSize.A4.getWidth(), PageSize.A4.getHeight());
        canvas.fill();

        // ── Fonts ────────────────────────────────────────────
        BaseFont sans = BaseFont.createFont(BaseFont.HELVETICA,      BaseFont.CP1252, BaseFont.NOT_EMBEDDED);
        BaseFont bold = BaseFont.createFont(BaseFont.HELVETICA_BOLD, BaseFont.CP1252, BaseFont.NOT_EMBEDDED);

        // ── Header card ──────────────────────────────────────
        PdfPTable headerTable = new PdfPTable(1);
        headerTable.setWidthPercentage(100);
        headerTable.setSpacingAfter(14);

        PdfPCell headerCell = new PdfPCell();
        headerCell.setBackgroundColor(WHITE);
        headerCell.setBorderColor(BORDER);
        headerCell.setBorderWidth(0.5f);
        headerCell.setPadding(18);

        // Brand row
        Paragraph brand = new Paragraph();
        brand.add(new Chunk("Reddit Gap Finder", new Font(bold, 18, Font.BOLD, TEXT)));
        brand.setSpacingAfter(4);
        headerCell.addElement(brand);

        Paragraph sub = new Paragraph("AI Tool Opportunity Report", new Font(sans, 11, Font.NORMAL, TEXT2));
        sub.setSpacingAfter(14);
        headerCell.addElement(sub);

        // Thin green divider line inside header
        PdfPTable divLine = new PdfPTable(1);
        divLine.setWidthPercentage(100);
        PdfPCell divCell = new PdfPCell(new Phrase(" "));
        divCell.setFixedHeight(1.5f);
        divCell.setBackgroundColor(RANK1_COLOR);
        divCell.setBorder(0);
        divLine.addCell(divCell);
        headerCell.addElement(divLine);

        // Meta row: keyword / date / count
        PdfPTable metaRow = new PdfPTable(3);
        metaRow.setWidthPercentage(100);
        metaRow.setSpacingBefore(12);

        addMetaCell(metaRow, "Keyword",     session.getKeyword(),                                                   sans, bold);
        addMetaCell(metaRow, "Date",        session.getCreatedAt().format(DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm")), sans, bold);
        addMetaCell(metaRow, "Ideas found", String.valueOf(ideas.size()),                                            sans, bold);
        headerCell.addElement(metaRow);

        headerTable.addCell(headerCell);
        doc.add(headerTable);

        // ── Section title ────────────────────────────────────
        Paragraph sectionTitle = new Paragraph("Top opportunities", new Font(bold, 12, Font.BOLD, TEXT));
        sectionTitle.setSpacingAfter(10);
        doc.add(sectionTitle);

        // ── Idea cards ───────────────────────────────────────
        Color[] rankAccents = { RANK1_COLOR, RANK2_COLOR, RANK3_COLOR };

        List<ProductIdea> sorted = ideas.stream()
            .sorted((a, b) -> Integer.compare(a.getRank(), b.getRank()))
            .toList();

        for (ProductIdea idea : sorted) {
            int idx = Math.min(idea.getRank() - 1, rankAccents.length - 1);
            Color accent = rankAccents[idx];

            PdfPTable cardTable = new PdfPTable(1);
            cardTable.setWidthPercentage(100);
            cardTable.setSpacingAfter(10);

            PdfPCell card = new PdfPCell();
            card.setBackgroundColor(BG_CARD);
            card.setBorderColor(BORDER);
            card.setBorderWidth(0.5f);
            card.setPadding(0);

            // Coloured top accent strip (2px, matches rank border-top)
            PdfPTable topStrip = new PdfPTable(1);
            topStrip.setWidthPercentage(100);
            PdfPCell stripCell = new PdfPCell(new Phrase(" "));
            stripCell.setFixedHeight(2.5f);
            stripCell.setBackgroundColor(accent);
            stripCell.setBorder(0);
            topStrip.addCell(stripCell);
            card.addElement(topStrip);

            // Card body padding wrapper
            PdfPTable body = new PdfPTable(1);
            body.setWidthPercentage(100);
            PdfPCell bodyCell = new PdfPCell();
            bodyCell.setBorder(0);
            bodyCell.setPadding(14);

            // Rank label
            Paragraph rankLabel = new Paragraph("Rank " + idea.getRank(), new Font(sans, 9, Font.NORMAL, TEXT3));
            rankLabel.setSpacingAfter(3);
            bodyCell.addElement(rankLabel);

            // Tool name
            Paragraph name = new Paragraph(idea.getName() != null ? idea.getName() : "—", new Font(bold, 15, Font.BOLD, TEXT));
            name.setSpacingAfter(12);
            bodyCell.addElement(name);

            // Fields grid (2 columns)
            PdfPTable fields = new PdfPTable(2);
            fields.setWidthPercentage(100);
            fields.setSpacingAfter(10);

            addIdeaField(fields, "Core feature",     idea.getCoreFeature(),     sans, bold, TEXT);
            addIdeaField(fields, "Target user",       idea.getTargetUser(),      sans, bold, TEXT);

            Color diffColor = getDifficultyColor(idea.getBuildDifficulty());
            addIdeaField(fields, "Build difficulty",  idea.getBuildDifficulty(), sans, bold, diffColor);
            bodyCell.addElement(fields);

            // Evidence box
            if (idea.getPainEvidence() != null && !idea.getPainEvidence().isBlank()) {
                PdfPTable evTable = new PdfPTable(1);
                evTable.setWidthPercentage(100);

                PdfPCell evCell = new PdfPCell();
                evCell.setBackgroundColor(BG_EVIDENCE);
                evCell.setBorderColor(BORDER);
                evCell.setBorderWidth(0.5f);
                evCell.setPadding(10);

                Paragraph evLabel = new Paragraph("Reddit signal", new Font(sans, 8, Font.NORMAL, TEXT3));
                evLabel.setSpacingAfter(4);
                evCell.addElement(evLabel);

                Paragraph evText = new Paragraph(idea.getPainEvidence(), new Font(sans, 10, Font.ITALIC, TEXT2));
                evCell.addElement(evText);
                evTable.addCell(evCell);
                bodyCell.addElement(evTable);
            }

            body.addCell(bodyCell);
            card.addElement(body);
            cardTable.addCell(card);
            doc.add(cardTable);
        }

        // ── Footer ───────────────────────────────────────────
        addPageDivider(doc, writer);
        doc.add(Chunk.NEWLINE);

        Paragraph footer = new Paragraph(
            "Generated by Reddit Gap Finder  ·  Powered by Ollama llama3.2  ·  Free & local",
            new Font(sans, 9, Font.NORMAL, TEXT3)
        );
        footer.setAlignment(Element.ALIGN_CENTER);
        doc.add(footer);

        doc.close();
        return baos.toByteArray();
    }

    // ── Helpers ──────────────────────────────────────────────

    private void addMetaCell(PdfPTable table, String label, String value, BaseFont sans, BaseFont bold) {
        PdfPCell cell = new PdfPCell();
        cell.setBorder(0);
        cell.setPaddingTop(10);
        cell.setPaddingBottom(2);
        cell.addElement(new Paragraph(label, new Font(sans, 9, Font.NORMAL, TEXT3)));
        cell.addElement(new Paragraph(value != null ? value : "—", new Font(bold, 11, Font.BOLD, TEXT)));
        table.addCell(cell);
    }

    private void addIdeaField(PdfPTable table, String label, String value,
                               BaseFont sans, BaseFont bold, Color valueColor) {
        PdfPCell cell = new PdfPCell();
        cell.setBorder(0);
        cell.setPaddingBottom(8);
        cell.addElement(new Paragraph(label, new Font(sans, 9, Font.NORMAL, TEXT3)));
        cell.addElement(new Paragraph(
            value != null && !value.isBlank() ? value : "—",
            new Font(sans, 11, Font.NORMAL, valueColor)
        ));
        table.addCell(cell);
    }

    private void addPageDivider(Document doc, PdfWriter writer) throws Exception {
        PdfContentByte cb = writer.getDirectContent();
        cb.setColorStroke(BORDER);
        cb.setLineWidth(0.5f);
        float y = writer.getVerticalPosition(false);
        cb.moveTo(48, y);
        cb.lineTo(PageSize.A4.getWidth() - 48, y);
        cb.stroke();
    }

    private Color getDifficultyColor(String difficulty) {
        if (difficulty == null) return TEXT;
        return switch (difficulty.trim().toLowerCase()) {
            case "easy"   -> DIFF_EASY;
            case "medium" -> DIFF_MEDIUM;
            case "hard"   -> DIFF_HARD;
            default       -> TEXT;
        };
    }
}
