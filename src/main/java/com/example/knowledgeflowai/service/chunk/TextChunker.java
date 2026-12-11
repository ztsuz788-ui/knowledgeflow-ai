package com.example.knowledgeflowai.service.chunk;

import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
public class TextChunker {

    // 每个文本块的最大字符数
    private static final int CHUNK_SIZE = 800;

    // 相邻文本块之间重叠的字符数
    private static final int OVERLAP_SIZE = 100;

    /**
     * 将完整文本拆分成多个 Chunk
     */
    public List<String> split(String text) {

        List<String> chunks = new ArrayList<>();

        if (text == null || text.isBlank()) {
            return chunks;
        }

        // 去除文本首尾空白
        text = text.trim();

        int start = 0;

        while (start < text.length()) {

            // 计算当前 Chunk 的结束位置
            int end = Math.min(start + CHUNK_SIZE, text.length());

            // 截取文本
            String chunk = text.substring(start, end).trim();

            if (!chunk.isEmpty()) {
                chunks.add(chunk);
            }

            // 最后一个 Chunk 已经处理完毕
            if (end == text.length()) {
                break;
            }

            // 下一个 Chunk 从重叠位置开始
            start = end - OVERLAP_SIZE;
        }

        return chunks;
    }
}