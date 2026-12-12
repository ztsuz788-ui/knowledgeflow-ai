package com.example.knowledgeflowai.service.rag;

import com.example.knowledgeflowai.entity.ChatMessage;
import com.example.knowledgeflowai.entity.KnowledgeDocument;
import com.example.knowledgeflowai.mapper.ChatMessageMapper;
import com.example.knowledgeflowai.mapper.KnowledgeDocumentMapper;
import com.example.knowledgeflowai.service.agent.KnowledgeBaseTools;
import com.example.knowledgeflowai.service.vector.VectorStoreService;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.document.Document;
import org.springframework.stereotype.Service;

import reactor.core.publisher.Flux;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class RagService {

    private final ChatClient chatClient;
    private final VectorStoreService vectorStoreService;
    private final KnowledgeDocumentMapper documentMapper;
    private final ChatMessageMapper messageMapper;
    private final KnowledgeBaseTools knowledgeBaseTools;

    public RagService(
            ChatClient.Builder chatClientBuilder,
            VectorStoreService vectorStoreService,
            KnowledgeDocumentMapper documentMapper,
            ChatMessageMapper messageMapper,
            KnowledgeBaseTools knowledgeBaseTools) {

        this.chatClient = chatClientBuilder.build();
        this.vectorStoreService = vectorStoreService;
        this.documentMapper = documentMapper;
        this.messageMapper = messageMapper;
        this.knowledgeBaseTools = knowledgeBaseTools;
    }

    /**
     * 普通 RAG 问答
     */
    public String ask(String question, Long userId) {

        RagContext context = prepare(question, userId);

        return chatClient.prompt()
                .user(context.prompt())
                .call()
                .content();
    }

    /**
     * RAG 流式问答
     */
    public Flux<String> streamPrompt(String prompt) {

        return chatClient.prompt()
                .user(prompt)
                .stream()
                .content();
    }

    /**
     * 支持工具调用的 Agent 流式问答
     *
     * userId 通过 ToolContext 传递给工具，
     * 避免异步执行时无法获取 SecurityContext。
     */
    public Flux<String> streamWithTools(
            String prompt,
            Long userId) {

        if (userId == null) {
            throw new IllegalArgumentException("用户ID不能为空");
        }

        return chatClient.prompt()
                .user(prompt)
                .tools(knowledgeBaseTools)
                .toolContext(Map.of("userId", userId))
                .stream()
                .content();
    }

    /**
     * 普通 RAG 检索
     */
    public RagContext prepare(
            String question,
            Long userId) {

        if (question == null || question.isBlank()) {
            throw new IllegalArgumentException("问题不能为空");
        }

        if (userId == null) {
            throw new IllegalArgumentException("用户ID不能为空");
        }

        // 1. 只检索当前用户自己的向量
        List<Document> documents =
                vectorStoreService.search(question, userId);

        // 2. 提取知识库文本
        String context = "";

        if (documents != null && !documents.isEmpty()) {
            context = documents.stream()
                    .map(Document::getText)
                    .collect(Collectors.joining("\n\n"));
        }

        // 3. 提取来源
        List<KnowledgeSource> sources = new ArrayList<>();

        if (documents != null) {

            for (Document document : documents) {

                Map<String, Object> metadata =
                        document.getMetadata();

                Long documentId = toLong(metadata.get("documentId"));
                Long chunkId = toLong(metadata.get("chunkId"));
                Integer chunkIndex =
                        toInteger(metadata.get("chunkIndex"));

                if (documentId == null) {
                    continue;
                }

                // 查询来源时再次验证用户归属
                KnowledgeDocument knowledgeDocument =
                        documentMapper.findById(documentId, userId);

                if (knowledgeDocument == null) {
                    continue;
                }

                sources.add(new KnowledgeSource(
                        documentId,
                        chunkId,
                        chunkIndex,
                        knowledgeDocument.getOriginalFilename()
                ));
            }
        }

        // 4. 构建 Prompt
        String prompt = buildPrompt(context, question);

        return new RagContext(prompt, sources);
    }

    /**
     * 支持多轮上下文的 RAG 检索
     */
    public RagContext prepareWithHistory(
            Long conversationId,
            String question,
            Long userId) {

        if (question == null || question.isBlank()) {
            throw new IllegalArgumentException("问题不能为空");
        }

        if (conversationId == null || userId == null) {
            throw new IllegalArgumentException("对话ID和用户ID不能为空");
        }

        // 1. 只读取当前用户自己的对话历史
        List<ChatMessage> messages =
                messageMapper.findByConversationId(
                        conversationId,
                        userId
                );

        // 2. 保留最近 10 条历史消息
        int startIndex = Math.max(0, messages.size() - 10);

        List<ChatMessage> recentMessages =
                messages.subList(startIndex, messages.size());

        // 3. 构建历史文本
        StringBuilder history = new StringBuilder();

        for (ChatMessage message : recentMessages) {

            String role = "user".equals(message.getRole())
                    ? "用户"
                    : "助手";

            history.append(role)
                    .append("：")
                    .append(message.getContent())
                    .append("\n");
        }

        // 4. 根据历史消息改写问题
        String searchQuestion = rewriteQuestion(
                history.toString(),
                question
        );

        // 5. 只检索当前用户自己的向量
        List<Document> documents =
                vectorStoreService.search(searchQuestion, userId);

        // 6. 提取知识库文本
        String context = "";

        if (documents != null && !documents.isEmpty()) {
            context = documents.stream()
                    .map(Document::getText)
                    .collect(Collectors.joining("\n\n"));
        }

        // 7. 提取来源
        List<KnowledgeSource> sources = new ArrayList<>();

        if (documents != null) {

            for (Document document : documents) {

                Map<String, Object> metadata =
                        document.getMetadata();

                Long documentId = toLong(metadata.get("documentId"));
                Long chunkId = toLong(metadata.get("chunkId"));
                Integer chunkIndex =
                        toInteger(metadata.get("chunkIndex"));

                if (documentId == null) {
                    continue;
                }

                // 再次验证文档归属
                KnowledgeDocument knowledgeDocument =
                        documentMapper.findById(documentId, userId);

                if (knowledgeDocument == null) {
                    continue;
                }

                sources.add(new KnowledgeSource(
                        documentId,
                        chunkId,
                        chunkIndex,
                        knowledgeDocument.getOriginalFilename()
                ));
            }
        }

        // 8. 构建最终 Prompt
        String prompt;

        if (context == null || context.isBlank()) {

            prompt = """
                    你是一个智能 AI 助手。

                    【历史对话】
                    %s

                    当前知识库中没有检索到与用户问题相关的资料。

                    请根据历史对话和你已有的通用知识回答用户问题。

                    要求：
                    1. 结合历史对话理解当前问题。
                    2. 如果用户使用“它”“这个”“那个”等指代词，
                       必须结合历史对话判断其具体指代对象。
                    3. 不要声称答案来自知识库。
                    4. 不要编造知识库引用或来源。
                    5. 如果不确定，应明确说明。
                    6. 使用清晰的结构组织回答。

                    【当前用户问题】
                    %s
                    """.formatted(history, question);

        } else {

            prompt = """
                    你是一个智能个人知识库助手。

                    【历史对话】
                    %s

                    【知识库检索结果】
                    %s

                    【当前用户问题】
                    %s

                    请遵循以下要求：

                    1. 结合历史对话理解用户当前问题。
                    2. 如果用户使用“它”“这个”“那个”等指代词，
                       必须结合历史对话判断其具体指代对象。
                    3. 优先使用知识库检索结果回答。
                    4. 如果知识库资料不足，可以使用模型已有的通用知识补充。
                    5. 明确区分知识库内容和模型补充内容。
                    6. 不要因为当前问题简短就忽略历史上下文。
                    7. 使用清晰的结构组织回答。
                    """.formatted(history, context, question);
        }

        return new RagContext(prompt, sources);
    }

    /**
     * 根据历史对话改写当前问题
     */
    private String rewriteQuestion(
            String history,
            String question) {

        if (history == null || history.isBlank()) {
            return question;
        }

        String rewrittenQuestion = chatClient.prompt()
                .user("""
                        你是一个问题改写助手。

                        请根据历史对话理解用户当前问题，
                        将当前问题改写成一个独立、完整、明确的问题，
                        用于知识库向量检索。

                        要求：
                        1. 保留用户原本想询问的内容。
                        2. 将“它”“这个”“那个”等指代词替换成明确对象。
                        3. 不要回答问题。
                        4. 不要添加历史中没有出现的主题。
                        5. 只输出改写后的问题，不要解释。

                        【历史对话】
                        %s

                        【当前问题】
                        %s

                        【改写后的问题】
                        """.formatted(history, question))
                .call()
                .content();

        if (rewrittenQuestion == null || rewrittenQuestion.isBlank()) {
            return question;
        }

        return rewrittenQuestion.trim();
    }

    /**
     * 构建普通 RAG Prompt
     */
    private String buildPrompt(String context, String question) {

        if (context == null || context.isBlank()) {

            return """
                    你是一个智能 AI 助手。

                    当前知识库中没有检索到与用户问题相关的资料。

                    请直接根据你已有的通用知识回答用户问题。

                    要求：
                    1. 正常理解并回答用户问题。
                    2. 不要声称答案来自知识库。
                    3. 不要编造知识库引用或来源。
                    4. 如果不确定，应明确说明。
                    5. 使用清晰的结构组织回答。

                    【用户问题】
                    %s
                    """.formatted(question);
        }

        return """
                你是一个智能个人知识库助手，负责帮助用户检索、理解、
                整理和分析知识库中的信息。

                请遵循以下原则：

                1. 优先使用知识库检索结果回答问题。
                2. 对检索到的信息进行归纳和分析。
                3. 如果知识库资料不足，可以使用模型已有的通用知识补充。
                4. 明确区分知识库内容和模型补充内容。
                5. 不得编造知识库中不存在的信息。
                6. 如果无法可靠回答，应明确告知用户。
                7. 使用清晰的结构组织回答。

                【知识库检索结果】
                %s

                【用户问题】
                %s

                请根据以上要求回答。
                """.formatted(context, question);
    }

    private Long toLong(Object value) {

        if (value instanceof Number number) {
            return number.longValue();
        }

        return null;
    }

    private Integer toInteger(Object value) {

        if (value instanceof Number number) {
            return number.intValue();
        }

        return null;
    }
}