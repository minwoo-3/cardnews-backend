package kr.edmakers.cardnews.generate;

import com.fasterxml.jackson.databind.JsonNode;
import kr.edmakers.cardnews.service.OpenAiService;
import kr.edmakers.cardnews.service.OpenAiService.Message;
import kr.edmakers.cardnews.service.TokenService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 카드뉴스/블로그/이미지 생성. (generate-text, generate-image, generate-blog, refine-image-prompt)
 * 생성 4종은 호출당 토큰 1개 차감(refine 제외 — 원본도 차감 안 함).
 */
@RestController
@RequestMapping("/api")
public class GenerateController {

    private final OpenAiService openai;
    private final TokenService tokenService;

    public GenerateController(OpenAiService openai, TokenService tokenService) {
        this.openai = openai;
        this.tokenService = tokenService;
    }

    private static String s(Object v) { return v == null ? "" : String.valueOf(v); }
    private static String trim(Object v) { return s(v).trim(); }

    // ───────── 카드뉴스 텍스트 ─────────
    @PostMapping("/generate-text")
    public JsonNode generateText(@RequestBody Map<String, Object> req) {
        tokenService.consume();

        String topic = trim(req.get("topic"));
        String target = trim(req.get("target"));
        String tone = trim(req.get("tone"));
        String source = trim(req.get("source"));
        int count = parseIntOr(req.get("count"), 8);

        boolean hasSource = !source.isEmpty();
        if (!hasSource && topic.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "주제를 입력하거나, 원문을 첨부해주세요.");
        }
        int total = Math.min(Math.max(count, 7), 10);

        StringBuilder user = new StringBuilder();
        if (!topic.isEmpty()) user.append("주제: ").append(topic).append("\n");
        if (!target.isEmpty()) user.append("타깃 독자: ").append(target).append("\n");
        if (!tone.isEmpty()) user.append("어투: ").append(tone).append("\n");
        user.append("슬라이드 수: ").append(total).append("장\n");
        if (hasSource) {
            user.append("\n[첨부 원문 — 아래 내용을 그대로 베끼지 말고, 핵심만 뽑아 새 문장으로 재구성할 것]\n")
                .append(source);
        }

        List<Message> input = new ArrayList<>();
        input.add(new Message("system", Prompts.CARDNEWS_SYSTEM));
        for (Prompts.Example ex : Prompts.FEWSHOT) {
            input.add(new Message("user", ex.input()));
            input.add(new Message("assistant", ex.outputJson()));
        }
        input.add(new Message("user", user.toString()));

        String out = openai.createResponse(input, "medium", "cardnews",
                openai.parse(Prompts.CARDNEWS_SCHEMA));
        return openai.parse(out);
    }

    // ───────── 블로그 글 ─────────
    @PostMapping("/generate-blog")
    public JsonNode generateBlog(@RequestBody Map<String, Object> req) {
        tokenService.consume();

        String topic = trim(req.get("topic"));
        String target = trim(req.get("target"));
        String tone = trim(req.get("tone"));
        String keyword = trim(req.get("keyword"));
        String source = trim(req.get("source"));
        int sections = parseIntOr(req.get("sections"), 4);

        boolean hasSource = !source.isEmpty();
        if (!hasSource && topic.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "주제를 입력하거나, 원문을 첨부해주세요.");
        }
        int total = Math.min(Math.max(sections, 3), 6);

        StringBuilder user = new StringBuilder();
        if (!topic.isEmpty()) user.append("주제: ").append(topic).append("\n");
        if (!keyword.isEmpty()) user.append("노리는 핵심 검색 키워드: ").append(keyword).append("\n");
        if (!target.isEmpty()) user.append("타깃 독자: ").append(target).append("\n");
        if (!tone.isEmpty()) user.append("어투: ").append(tone).append("\n");
        user.append("본문 섹션 수: ").append(total).append("개 (각 섹션 충분히 길게, 전체 2,000자 이상)\n");
        if (hasSource) {
            user.append("\n[첨부 원문 — 아래 내용을 그대로 베끼지 말고, 핵심만 뽑아 새 문장으로 재구성하고 출처를 표기할 것]\n")
                .append(source);
        }

        List<Message> input = List.of(
                new Message("system", Prompts.BLOG_SYSTEM),
                new Message("user", user.toString())
        );
        String out = openai.createResponse(input, "low", "blogpost",
                openai.parse(Prompts.BLOG_SCHEMA));
        return openai.parse(out);
    }

    // ───────── 표지/삽화 이미지 ─────────
    @PostMapping("/generate-image")
    public Map<String, String> generateImage(@RequestBody Map<String, Object> req) {
        tokenService.consume();

        String prompt = trim(req.get("prompt"));
        if (prompt.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "이미지 프롬프트(prompt)가 필요합니다.");
        }
        // 네거티브가 없으면 보강 (no text / no letters 둘 다 없을 때)
        String finalPrompt = prompt.matches("(?si).*(no\\s+text|no\\s+letters).*")
                ? prompt
                : prompt + Prompts.IMAGE_NEGATIVE_SUFFIX;

        String image = openai.generateImage(finalPrompt, "1024x1536");
        return Map.of("image", image);
    }

    // ───────── 표지 프롬프트 다듬기 (토큰 차감 없음) ─────────
    @PostMapping("/refine-image-prompt")
    public Map<String, String> refine(@RequestBody Map<String, Object> req) {
        String draft = trim(req.get("draft"));
        String headline = trim(req.get("headline"));
        String sub = trim(req.get("sub"));
        if (draft.isEmpty() && headline.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "다듬을 프롬프트나 표지 헤드라인이 필요합니다.");
        }
        String user = "표지 헤드라인: " + (headline.isEmpty() ? "(없음)" : headline)
                + "\n부제: " + (sub.isEmpty() ? "(없음)" : sub)
                + "\n초안 프롬프트(다듬어줘): " + (draft.isEmpty()
                    ? "(없음 — 헤드라인·부제 기반으로 내용에 맞게 새로 작성)" : draft);

        List<Message> input = List.of(
                new Message("system", Prompts.REFINE_SYSTEM),
                new Message("user", user)
        );
        String prompt = openai.createResponse(input, "low", null, null).trim();
        return Map.of("prompt", prompt);
    }

    private static int parseIntOr(Object v, int def) {
        if (v == null) return def;
        try { return Integer.parseInt(String.valueOf(v).trim()); }
        catch (NumberFormatException e) { return def; }
    }
}
