package kr.edmakers.cardnews.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;

import java.time.Duration;
import java.util.List;

/**
 * OpenAI 호출 (서버 전용 — 키는 절대 브라우저로 안 나감).
 * 기존 src/lib/openai.js + 라우트들이 쓰던 Responses API / Images API 를 그대로 HTTP 호출로 재현.
 */
@Service
public class OpenAiService {

    private static final Logger log = LoggerFactory.getLogger(OpenAiService.class);

    private final String apiKey;
    public final String textModel;
    public final String imageModel;
    private final ObjectMapper om = new ObjectMapper();
    private final RestClient http;

    public OpenAiService(
            @Value("${openai.api-key}") String apiKey,
            @Value("${openai.text-model}") String textModel,
            @Value("${openai.image-model}") String imageModel) {
        this.apiKey = apiKey;
        this.textModel = textModel;
        this.imageModel = imageModel;
        this.http = RestClient.builder()
                .baseUrl("https://api.openai.com/v1")
                .build();
    }

    private void requireKey() {
        if (apiKey == null || apiKey.isBlank()) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
                    "OPENAI_API_KEY 환경변수가 없습니다.");
        }
    }

    /** 대화 메시지 한 줄 (role, content). */
    public record Message(String role, String content) {}

    /**
     * Responses API 호출 — JSON 스키마 강제. output_text(JSON 문자열) 반환.
     * @param schema null 이면 일반 텍스트 출력 (refine-image-prompt 처럼)
     */
    public String createResponse(List<Message> input, String effort,
                                 String schemaName, JsonNode schema) {
        requireKey();
        ObjectNode body = om.createObjectNode();
        body.put("model", textModel);
        body.set("reasoning", om.createObjectNode().put("effort", effort));

        ArrayNode arr = body.putArray("input");
        for (Message m : input) {
            ObjectNode node = arr.addObject();
            node.put("role", m.role());
            node.put("content", m.content());
        }
        if (schema != null) {
            ObjectNode format = om.createObjectNode();
            format.put("type", "json_schema");
            format.put("name", schemaName);
            format.put("strict", false);
            format.set("schema", schema);
            body.set("text", om.createObjectNode().set("format", format));
        }

        JsonNode resp = withRetry(() -> http.post()
                .uri("/responses")
                .header("Authorization", "Bearer " + apiKey)
                .header("Content-Type", "application/json")
                .body(body.toString())
                .retrieve()
                .body(JsonNode.class), 2, 1000);

        return extractOutputText(resp);
    }

    /** Responses API 응답에서 텍스트를 안전하게 추출 (output_text 우선, 없으면 output 배열 순회). */
    private String extractOutputText(JsonNode resp) {
        if (resp == null) return "";
        JsonNode ot = resp.get("output_text");
        if (ot != null && ot.isTextual() && !ot.asText().isBlank()) return ot.asText();

        StringBuilder sb = new StringBuilder();
        JsonNode output = resp.get("output");
        if (output != null && output.isArray()) {
            for (JsonNode item : output) {
                JsonNode content = item.get("content");
                if (content != null && content.isArray()) {
                    for (JsonNode c : content) {
                        JsonNode text = c.get("text");
                        if (text != null && text.isTextual()) sb.append(text.asText());
                    }
                }
            }
        }
        return sb.toString();
    }

    /** Images API 호출 — data URL(base64 png) 반환. */
    public String generateImage(String prompt, String size) {
        requireKey();
        ObjectNode body = om.createObjectNode();
        body.put("model", imageModel);
        body.put("prompt", prompt);
        body.put("size", size);
        body.put("n", 1);

        JsonNode resp = withRetry(() -> http.post()
                .uri("/images/generations")
                .header("Authorization", "Bearer " + apiKey)
                .header("Content-Type", "application/json")
                .body(body.toString())
                .retrieve()
                .body(JsonNode.class), 2, 2000);

        JsonNode b64 = resp == null ? null
                : resp.path("data").path(0).get("b64_json");
        if (b64 == null || !b64.isTextual()) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "이미지 응답에 b64_json 이 없습니다.");
        }
        return "data:image/png;base64," + b64.asText();
    }

    /** JSON 문자열 → JsonNode 파싱 헬퍼. */
    public JsonNode parse(String json) {
        try {
            return om.readTree(json);
        } catch (Exception e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "응답 JSON 파싱 실패", e);
        }
    }

    // 지수 백오프 재시도 (기존 withRetry 포팅)
    private <T> T withRetry(java.util.function.Supplier<T> fn, int retries, long baseDelayMs) {
        RuntimeException last = null;
        for (int attempt = 0; attempt <= retries; attempt++) {
            try {
                return fn.get();
            } catch (RuntimeException e) {
                last = e;
                if (attempt == retries) break;
                long delay = baseDelayMs * (long) Math.pow(2, attempt);
                log.warn("[OpenAI] 시도 {}/{} 실패 — {}ms 후 재시도: {}",
                        attempt + 1, retries + 1, delay, e.getMessage());
                try { Thread.sleep(Duration.ofMillis(delay).toMillis()); }
                catch (InterruptedException ie) { Thread.currentThread().interrupt(); }
            }
        }
        throw last;
    }
}
