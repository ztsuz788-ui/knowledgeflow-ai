package com.example.knowledgeflowai.service.parser;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

@Component
public class DocumentParser {

    /**
     * 根据文件类型解析文档
     */
    public String parse(Path filePath, String fileType) throws IOException {

        if ("TXT".equalsIgnoreCase(fileType)) {
            return parseTxt(filePath);
        }

        if ("PDF".equalsIgnoreCase(fileType)) {
            return parsePdf(filePath);
        }

        throw new IllegalArgumentException("不支持的文件类型：" + fileType);
    }

    /**
     * 解析 TXT 文件
     */
    private String parseTxt(Path filePath) throws IOException {

        byte[] bytes = Files.readAllBytes(filePath);

        // 1. 优先尝试 UTF-8
        try {
            return StandardCharsets.UTF_8
                    .newDecoder()
                    .decode(java.nio.ByteBuffer.wrap(bytes))
                    .toString();
        } catch (java.nio.charset.CharacterCodingException e) {
            // 2. UTF-8 解码失败，尝试 GB18030
            return new String(bytes, Charset.forName("GB18030"));
        }
    }

    /**
     * 解析 PDF 文件
     */
    private String parsePdf(Path filePath) throws IOException {

        try (PDDocument document = Loader.loadPDF(filePath.toFile())) {

            PDFTextStripper stripper = new PDFTextStripper();

            return stripper.getText(document);
        }
    }
}