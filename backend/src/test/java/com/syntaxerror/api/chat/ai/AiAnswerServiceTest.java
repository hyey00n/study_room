package com.syntaxerror.api.chat.ai;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.syntaxerror.api.chat.NoteSearcher;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class AiAnswerServiceTest {

    private static final String NO_KEY = "";
    private static final String URL = "http://localhost:9/none"; // 실제로는 호출하지 않는 주소

    private static AiAnswerService service(String apiKey) {
        return new AiAnswerService(apiKey, URL, "gpt-4o-mini", 500, 0.2, 20, new AiUsageLimiter(5, 5));
    }

    private static NoteSearcher.Hit hit(long id, String title, String content) {
        NoteSearcher.Note note = new NoteSearcher.Note(id, title, "인증", List.of(), content, LocalDate.of(2026, 12, 1));
        return new NoteSearcher.Hit(note, 10, "미리보기");
    }

    @Test
    void 키가_없으면_AI를_쓰지_않고_빈_값을_돌려준다() {
        AiAnswerService service = service(NO_KEY);

        assertFalse(service.isEnabled());
        assertEquals(Optional.empty(), service.answer("jwt가 뭐야?", List.of("jwt"), List.of(hit(1, "JWT", "내용")), "a"));
    }

    @Test
    void 키가_있으면_사용할_수_있다() {
        assertTrue(service("키가_있다고_치자").isEnabled());
    }

    @Test
    void 보낼_요청에_모델과_낮은_temperature와_질문이_들어간다() throws Exception {
        String body = service("키").buildBody("jwt가 뭐야?", List.of("jwt"), List.of(hit(1, "JWT 구조", "JWT는 토큰이에요.")));

        JsonNode json = new ObjectMapper().readTree(body);
        assertEquals("gpt-4o-mini", json.path("model").asText());
        assertEquals(0.2, json.path("temperature").asDouble());
        assertEquals(500, json.path("max_completion_tokens").asInt());
        assertEquals("system", json.path("messages").path(0).path("role").asText());
        assertEquals("user", json.path("messages").path(1).path("role").asText());
        String userText = json.path("messages").path(1).path("content").asText();
        assertTrue(userText.contains("JWT 구조"));
        assertTrue(userText.contains("JWT는 토큰이에요."));
        assertTrue(userText.contains("jwt가 뭐야?"));
    }

    @Test
    void 노트는_최대_3개까지만_보낸다() {
        List<NoteSearcher.Hit> hits = List.of(
                hit(1, "첫째", "내용"), hit(2, "둘째", "내용"), hit(3, "셋째", "내용"), hit(4, "넷째", "내용"));

        String text = AiPrompt.userMessage("질문", List.of("내용"), hits);

        assertTrue(text.contains("셋째"));
        assertFalse(text.contains("넷째"));
    }

    @Test
    void 응답에서_답변_글자만_꺼낸다() throws Exception {
        String json = "{\"choices\":[{\"message\":{\"role\":\"assistant\",\"content\":\"  JWT는 토큰이에요.  \"}}]}";

        assertEquals(Optional.of("JWT는 토큰이에요."), service("키").extractText(json));
    }

    @Test
    void 답변이_비어_있으면_빈_값이다() throws Exception {
        assertEquals(Optional.empty(), service("키").extractText("{\"choices\":[]}"));
        assertEquals(Optional.empty(), service("키").extractText("{\"choices\":[{\"message\":{\"content\":\"\"}}]}"));
    }

    @Test
    void 오류_응답에서는_오류_종류만_꺼낸다() {
        AiAnswerService service = service("키");

        assertEquals("invalid_api_key", service.errorKind("{\"error\":{\"code\":\"invalid_api_key\",\"message\":\"비밀\"}}"));
        assertEquals("server_error", service.errorKind("{\"error\":{\"type\":\"server_error\"}}"));
        assertEquals("unknown", service.errorKind("JSON 이 아니에요"));
    }
}
