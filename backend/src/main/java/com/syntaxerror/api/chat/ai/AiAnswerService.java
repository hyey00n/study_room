package com.syntaxerror.api.chat.ai;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.syntaxerror.api.chat.NoteSearcher;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/**
 * 찾은 노트를 AI 에게 보내서 설명하는 답을 받아와요. (OpenAI 의 chat/completions 방식)
 *
 * 아래 경우에는 AI 를 부르지 않고 빈 값(Optional.empty)을 돌려줘요. 그러면 챗봇이 원래 방식(노트 목록)으로 답해요.
 *  - API 키가 없다 (.env 의 AI_API_KEY 가 비어 있다)
 *  - 오늘 쓸 수 있는 횟수를 다 썼다
 *  - AI 서버가 오류를 냈다 / 너무 오래 걸렸다
 */
@Service
public class AiAnswerService {

    private static final Logger log = LoggerFactory.getLogger(AiAnswerService.class);

    private final String apiKey;
    private final String apiUrl;
    private final String model;
    private final int maxTokens;
    private final double temperature;
    private final Duration timeout;
    private final AiUsageLimiter limiter;

    private final HttpClient httpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
    private final ObjectMapper objectMapper = new ObjectMapper();

    public AiAnswerService(
            @Value("${ai.api-key:}") String apiKey,
            @Value("${ai.api-url}") String apiUrl,
            @Value("${ai.model}") String model,
            @Value("${ai.max-tokens:500}") int maxTokens,
            @Value("${ai.temperature:0.2}") double temperature,
            @Value("${ai.timeout-seconds:20}") int timeoutSeconds,
            AiUsageLimiter limiter) {
        this.apiKey = apiKey == null ? "" : apiKey.trim();
        this.apiUrl = apiUrl;
        this.model = model;
        this.maxTokens = maxTokens;
        this.temperature = temperature;
        this.timeout = Duration.ofSeconds(timeoutSeconds);
        this.limiter = limiter;
    }

    public boolean isEnabled() {
        return !apiKey.isEmpty();
    }

    /**
     * question: 방문자의 질문, keywords: 질문에서 뽑은 검색 단어,
     * hits: 찾은 노트(관련 있는 순), clientId: 횟수를 셀 방문자 구분값(IP)
     */
    public Optional<String> answer(
            String question, List<String> keywords, List<NoteSearcher.Hit> hits, String clientId) {
        if (!isEnabled() || hits.isEmpty() || !limiter.tryUse(clientId)) {
            return Optional.empty();
        }
        try {
            HttpRequest request = HttpRequest.newBuilder(URI.create(apiUrl))
                    .timeout(timeout)
                    .header("Content-Type", "application/json")
                    .header("Authorization", "Bearer " + apiKey)
                    .POST(HttpRequest.BodyPublishers.ofString(buildBody(question, keywords, hits)))
                    .build();
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) {
                // 키·모델 이름·잔액 문제는 이 로그로 알 수 있어요. (오류 문장에는 키 일부가 섞일 수 있어 종류만 남겨요)
                log.warn("AI 호출 실패: HTTP {} ({})", response.statusCode(), errorKind(response.body()));
                return Optional.empty();
            }
            return extractText(response.body());
        } catch (IOException e) {
            log.warn("AI 호출 실패: {}", e.getClass().getSimpleName());
            return Optional.empty();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return Optional.empty();
        }
    }

    /** AI 서버로 보낼 JSON 글을 만든다. temperature 가 낮을수록 같은 질문에 비슷한 답이 나와요. */
    String buildBody(String question, List<String> keywords, List<NoteSearcher.Hit> hits)
            throws JsonProcessingException {
        Map<String, Object> body = Map.of(
                "model", model,
                "temperature", temperature,
                "max_completion_tokens", maxTokens,
                "messages", List.of(
                        Map.of("role", "system", "content", AiPrompt.SYSTEM),
                        Map.of("role", "user", "content", AiPrompt.userMessage(question, keywords, hits))));
        return objectMapper.writeValueAsString(body);
    }

    /** AI 가 보낸 JSON 에서 답변 글자만 꺼낸다. 글자가 없으면 빈 값. */
    Optional<String> extractText(String json) throws JsonProcessingException {
        String answer = objectMapper.readTree(json).path("choices").path(0).path("message").path("content").asText("");
        answer = answer.trim();
        return answer.isEmpty() ? Optional.empty() : Optional.of(answer);
    }

    /** 오류 응답에서 오류 종류(예: invalid_api_key, insufficient_quota, model_not_found)만 꺼낸다. */
    String errorKind(String json) {
        try {
            JsonNode error = objectMapper.readTree(json).path("error");
            String code = error.path("code").asText("");
            return code.isEmpty() ? error.path("type").asText("unknown") : code;
        } catch (IOException e) {
            return "unknown";
        }
    }
}
