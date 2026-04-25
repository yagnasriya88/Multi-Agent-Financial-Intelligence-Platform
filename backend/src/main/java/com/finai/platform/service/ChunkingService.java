package com.finai.platform.service;

import lombok.extern.slf4j.Slf4j;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFParagraph;
import org.springframework.stereotype.Service;

import java.io.InputStream;
import java.util.*;

@Service
@Slf4j
public class ChunkingService {

    private static final int CHUNK_SIZE = 512;    // tokens (approx chars / 4)
    private static final int CHUNK_OVERLAP = 64;  // token overlap
    private static final int CHARS_PER_TOKEN = 4; // rough estimate

    public String extractText(InputStream inputStream, String contentType) {
        try {
            return switch (contentType) {
                case "application/pdf" -> extractPdfText(inputStream);
                case "application/vnd.openxmlformats-officedocument.wordprocessingml.document" ->
                        extractDocxText(inputStream);
                case "text/plain" -> new String(inputStream.readAllBytes());
                default -> throw new IllegalArgumentException("Unsupported content type: " + contentType);
            };
        } catch (Exception e) {
            throw new RuntimeException("Failed to extract text", e);
        }
    }

    private String extractPdfText(InputStream inputStream) throws Exception {
        byte[] bytes = inputStream.readAllBytes();
        try (PDDocument document = Loader.loadPDF(bytes)) {
            PDFTextStripper stripper = new PDFTextStripper();
            return stripper.getText(document);
        }
    }

    private String extractDocxText(InputStream inputStream) throws Exception {
        try (XWPFDocument document = new XWPFDocument(inputStream)) {
            StringBuilder text = new StringBuilder();
            for (XWPFParagraph paragraph : document.getParagraphs()) {
                text.append(paragraph.getText()).append("\n");
            }
            return text.toString();
        }
    }

    public List<ChunkResult> chunkText(String text, UUID documentId) {
        List<ChunkResult> chunks = new ArrayList<>();
        int chunkCharSize = CHUNK_SIZE * CHARS_PER_TOKEN;
        int overlapChars = CHUNK_OVERLAP * CHARS_PER_TOKEN;

        // Split by paragraphs first for section awareness
        String[] paragraphs = text.split("\n\n+");
        StringBuilder currentChunk = new StringBuilder();
        int chunkIndex = 0;
        int currentPage = 1;
        int charCount = 0;

        for (String paragraph : paragraphs) {
            // Estimate page breaks (roughly 3000 chars per page)
            charCount += paragraph.length();
            currentPage = (charCount / 3000) + 1;

            if (currentChunk.length() + paragraph.length() > chunkCharSize
                    && !currentChunk.isEmpty()) {
                // Save current chunk
                chunks.add(new ChunkResult(
                        currentChunk.toString().trim(),
                        chunkIndex++,
                        currentPage,
                        detectSection(currentChunk.toString()),
                        estimateTokens(currentChunk.toString())
                ));

                // Keep overlap from the end of current chunk
                String chunkStr = currentChunk.toString();
                int overlapStart = Math.max(0, chunkStr.length() - overlapChars);
                currentChunk = new StringBuilder(chunkStr.substring(overlapStart));
            }

            currentChunk.append(paragraph).append("\n\n");
        }

        // Don't forget the last chunk
        if (!currentChunk.isEmpty()) {
            chunks.add(new ChunkResult(
                    currentChunk.toString().trim(),
                    chunkIndex,
                    currentPage,
                    detectSection(currentChunk.toString()),
                    estimateTokens(currentChunk.toString())
            ));
        }

        log.info("Created {} chunks for document {}", chunks.size(), documentId);
        return chunks;
    }

    private String detectSection(String text) {
        String firstLine = text.lines().findFirst().orElse("").trim();
        // Heuristic: if the first line is short and looks like a heading
        if (firstLine.length() < 100 && firstLine.matches("^[A-Z0-9].*")) {
            return firstLine;
        }
        return null;
    }

    private int estimateTokens(String text) {
        return text.length() / CHARS_PER_TOKEN;
    }

    public record ChunkResult(String content, int chunkIndex, int pageNumber,
                               String section, int tokenCount) {}
}
