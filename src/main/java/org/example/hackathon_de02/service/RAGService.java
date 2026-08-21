package org.example.hackathon_de02.service;

import lombok.RequiredArgsConstructor;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.chat.prompt.SystemPromptTemplate;
import org.springframework.ai.document.Document;
import org.springframework.ai.reader.tika.TikaDocumentReader;
import org.springframework.ai.transformer.splitter.TokenTextSplitter;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.ai.vectorstore.pgvector.PgVectorStore;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class RAGService {
    private final PgVectorStore pgVectorStore;
    private final ChatClient chatClient;
    private static final String FALLBACK_MESSAGE =
            "Xin lỗi, thông tin trong tài liệu nội bộ hiện tại không đủ để trả lời " +
                    "câu hỏi này. Vui lòng liên hệ bộ phận HR hoặc số hotline để được hỗ trợ";

    private static final String SYSTEM_PROMPT_TEMPLATE = """
            Bạn là một trợ lý ảo thông minh, hỗ trợ giải đáp thắc mắc.

            Hãy sử dụng PHẦN NGỮ CẢNH (CONTEXT) dưới đây để trả lời câu hỏi người dùng.

            YÊU CẦU NGHIÊM NGẶT:
            1. Chỉ trả lời thông tin được cung cấp trong PHẦN NGỮ CẢNH.
            2. Tuyệt đối không tự bịa hoặc suy luận thông tin không có trong CONTEXT.
            3. Nếu CONTEXT không chứa thông tin cần thiết, hãy trả lời chính xác:
            "Xin lỗi, thông tin trong tài liệu nội bộ hiện tại không đủ để trả lời
            câu hỏi này. Vui lòng liên hệ bộ phận HR hoặc số hotline để được hỗ trợ"

            PHẦN NGỮ CẢNH:
            ${context}
            """;

    public String ingest(Resource resource) {
        if(resource == null || !resource.exists()){
            throw new IllegalArgumentException("Tài liệu không tồn tại");
        }
        TikaDocumentReader reader = new TikaDocumentReader(resource);
        List<Document> documents = reader.get();
        TokenTextSplitter splitter = TokenTextSplitter.builder()
                .withChunkSize(800)
                .withMinChunkSizeChars(5)
                .withKeepSeparator(true)
                .withMaxNumChunks(10000)
                .build();
        List<Document> chunkedDocuments = splitter.apply(documents);
        pgVectorStore.accept(chunkedDocuments);
        return "Đã được vector hóa và lưu vào CSDL";
    }

    public String chatWithContext(
            String userQuery,
            String conversationId
    ) {

        if (userQuery == null || userQuery.isBlank()) {
            throw new IllegalArgumentException("userQuery không được để trống");
        }

        SearchRequest searchRequest = SearchRequest.builder()
                .query(userQuery)
                .topK(5)
                .similarityThreshold(0.6)
                .build();

        List<Document> documents =
                pgVectorStore.similaritySearch(searchRequest);

        if (documents.isEmpty()) {
            return FALLBACK_MESSAGE;
        }

        String context = documents.stream()
                .map(Document::getText)
                .collect(Collectors.joining("\n\n---\n\n"));

        SystemPromptTemplate promptTemplate =
                new SystemPromptTemplate(SYSTEM_PROMPT_TEMPLATE);

        Message systemMessage = promptTemplate.createMessage(
                Map.of("context", context)
        );

        UserMessage userMessage = new UserMessage(userQuery);

        Prompt prompt = new Prompt(
                systemMessage,
                userMessage
        );

        return chatClient.prompt(prompt)
                .advisors(advisorSpec ->
                        advisorSpec.param(
                                "chat_memory_conversation_id",
                                conversationId
                        )
                )
                .call()
                .content();
    }
}
