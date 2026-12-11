package com.example.knowledgeflowai.controller;

import com.example.knowledgeflowai.service.ChatConversationService;
import com.example.knowledgeflowai.service.rag.RagContext;
import com.example.knowledgeflowai.service.rag.RagService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.http.codec.ServerSentEvent;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

@RestController
@RequestMapping("/api/ai")
public class AiTestController {

    private static final Logger log =
            LoggerFactory.getLogger(AiTestController.class);

    private final RagService ragService;
    private final ObjectMapper objectMapper;
    private final ChatConversationService conversationService;

    public AiTestController(
            RagService ragService,
            ObjectMapper objectMapper,
            ChatConversationService conversationService) {

        this.ragService = ragService;
        this.objectMapper = objectMapper;
        this.conversationService = conversationService;
    }

    /**
     * 普通 RAG 问答
     */
    @GetMapping("/chat")
    public String chat(
            @RequestParam(defaultValue = "你好，请介绍一下自己") String message) {

        log.info("收到 RAG 聊天请求：{}", message);

        return ragService.ask(message);
    }

    /**
     * 支持历史上下文和工具调用的流式问答
     */
    @GetMapping(
            value = "/chat/stream",
            produces = MediaType.TEXT_EVENT_STREAM_VALUE
    )
    public Flux<ServerSentEvent<String>> chatStream(
            @RequestParam Long conversationId,
            @RequestParam(defaultValue = "你好，请介绍一下自己") String message) {

        log.info(
                "收到 RAG + Agent 流式聊天请求，conversationId={}，message={}",
                conversationId,
                message
        );

        // 1. 读取历史记录并构建 RAG Prompt
        RagContext context =
                ragService.prepareWithHistory(conversationId, message);

        // 2. 保存本轮用户问题
        conversationService.saveMessage(
                conversationId,
                "user",
                message
        );

        // 3. 序列化知识库来源
        String sourcesJson;

        try {
            sourcesJson = objectMapper.writeValueAsString(
                    context.sources()
            );
        } catch (JacksonException e) {
            throw new IllegalStateException("来源信息序列化失败", e);
        }

        // 4. 创建来源 SSE 事件
        ServerSentEvent<String> sourceEvent =
                ServerSentEvent.<String>builder(sourcesJson)
                        .event("sources")
                        .build();

        Flux<ServerSentEvent<String>> sourceFlux =
                Flux.just(sourceEvent);

        // 5. 收集完整 AI 回答
        StringBuilder fullAnswer = new StringBuilder();

        Flux<ServerSentEvent<String>> answerFlux =
                ragService.streamWithTools(context.prompt())
                        .doOnNext(fullAnswer::append)
                        .map(content ->
                                ServerSentEvent.<String>builder(content).build()
                        )
                        .doOnError(error ->
                                log.error("RAG + Agent 流式调用失败", error)
                        )
                        .doOnComplete(() -> {

                            String answer = fullAnswer.toString();

                            if (!answer.isBlank()) {

                                conversationService.saveMessage(
                                        conversationId,
                                        "assistant",
                                        answer
                                );

                                log.info(
                                        "AI 回答已保存，conversationId={}",
                                        conversationId
                                );
                            }
                        });

        // 6. 先发送来源，再发送 AI 回答
        return Flux.concat(sourceFlux, answerFlux);
    }
}