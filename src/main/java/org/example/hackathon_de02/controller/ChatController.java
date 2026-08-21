package org.example.hackathon_de02.controller;

import lombok.RequiredArgsConstructor;
import org.example.hackathon_de02.service.MovieService;
import org.example.hackathon_de02.service.RAGService;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.vectorstore.QuestionAnswerAdvisor;
import org.springframework.core.io.Resource;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;


@RestController
@RequestMapping("/api/v1/chat")
@RequiredArgsConstructor
public class ChatController {
    private final RAGService ragService;
    private final ChatClient chatClient;
    private final MovieService movieService;

    @PostMapping("/ingest")
    public ResponseEntity<String> ingestDocument(@RequestParam("file") MultipartFile file){
        Resource resource = file.getResource();

        return ResponseEntity.ok().body(ragService.ingest(resource)+"\nTên tài liệu: "+file.getOriginalFilename());
    }

    @PostMapping
    public String chat(@RequestParam String userMessage,
                       @RequestParam String conversationId){
        return chatClient.prompt()
                .system("""
                        Bạn là trợ lý AI, hãy sử dụng các tool để trả lời câu hỏi của người dùng.
                        
                        Yêu cầu nghiêm ngặt:
                        1. Chỉ sử dụng các tool để trả lời câu hỏi
                        2. Nếu không có dữ liệu trả về hoặc dữ liệu trả về null hãy lịch sự trả lời chính xác như sau: "Xin lỗi,
                        tôi không có đủ thông tin để trả lời câu hỏi của bạn, bạn có thể hỏi câu hỏi khác"
                        3. Tuyệt đối không bịa thông tin để trả lời.
                        """)
                .user(userMessage)
                .advisors(advisorSpec -> advisorSpec.param("chat_memory_conversation_id",conversationId))
                .tools(movieService)
                .call()
                .content();
    }
}