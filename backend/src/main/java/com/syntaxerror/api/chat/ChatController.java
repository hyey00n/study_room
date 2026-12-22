package com.syntaxerror.api.chat;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 챗봇 API (POST /api/chat). 누구나 쓸 수 있고, 질문을 ChatService 에 넘기기만 한다.
 * 방문자 주소(IP)는 AI 사용 횟수를 세는 데 쓴다. (배포할 때 프록시 뒤에 두면 주소를 따로 읽어야 해요)
 */
@RestController
@RequestMapping("/api")
public class ChatController {

    private final ChatService chatService;

    public ChatController(ChatService chatService) {
        this.chatService = chatService;
    }

    @PostMapping("/chat")
    public ChatResponse chat(@Valid @RequestBody ChatRequest request, HttpServletRequest http) {
        return chatService.reply(request.message(), http.getRemoteAddr());
    }
}
