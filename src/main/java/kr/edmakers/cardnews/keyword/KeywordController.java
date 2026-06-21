package kr.edmakers.cardnews.keyword;

import com.fasterxml.jackson.databind.JsonNode;
import jakarta.servlet.http.HttpServletRequest;
import kr.edmakers.cardnews.generate.Prompts;
import kr.edmakers.cardnews.service.*;
import kr.edmakers.cardnews.service.OpenAiService.Message;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.*;

/**
 * 키워드 분석/트렌드. (keywords, keyword-seeds, trend)
 * keywords/trend 는 IP당 rate limit. keyword-seeds 는 OpenAI 로 시드 추천.
 */
@RestController
@RequestMapping("/api")
public class KeywordController {

    private final NaverAdService naverAd;
    private final NaverDatalabService datalab;
    private final OpenAiService openai;
    private final RateLimiter rateLimiter;

    public KeywordController(NaverAdService naverAd, NaverDatalabService datalab,
                             OpenAiService openai, RateLimiter rateLimiter) {
        this.naverAd = naverAd;
        this.datalab = datalab;
        this.openai = openai;
        this.rateLimiter = rateLimiter;
    }

    private static String clientIp(HttpServletRequest req) {
        String xff = req.getHeader("x-forwarded-for");
        if (xff != null && !xff.isBlank()) return xff.split(",")[0].trim();
        return req.getRemoteAddr() != null ? req.getRemoteAddr() : "local";
    }

    // ───────── 키워드도구 조회 ─────────
    @PostMapping("/keywords")
    public Map<String, Object> keywords(@RequestBody Map<String, Object> req, HttpServletRequest http) {
        RateLimiter.Result rl = rateLimiter.check(clientIp(http));
        if (!rl.ok()) {
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,
                    "요청이 너무 많아요. " + rl.retryAfterSec() + "초 후 다시 시도해주세요.");
        }

        Object raw = req.get("seeds");
        List<String> list = new ArrayList<>();
        if (raw instanceof List<?> l) {
            for (Object o : l) {
                String s = String.valueOf(o == null ? "" : o).replaceAll("\\s+", "");
                if (!s.isEmpty()) list.add(s);
            }
        } else if (raw != null) {
            String s = String.valueOf(raw).replaceAll("\\s+", "");
            if (!s.isEmpty()) list.add(s);
        }
        if (list.size() > 5) list = list.subList(0, 5);
        if (list.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "시드 키워드를 1~5개 입력해주세요.");
        }

        JsonNode data = naverAd.callAdApi("/keywordstool",
                Map.of("hintKeywords", String.join(",", list), "showDetail", "1"));

        List<KeywordScoring.Row> rows = KeywordScoring.sortGolden(
                KeywordScoring.parse(data.get("keywordList")));
        if (rows.size() > 30) rows = rows.subList(0, 30);

        return Map.of("seeds", list, "rows", rows);
    }

    // ───────── 주제 → 시드 키워드 추천 ─────────
    @PostMapping("/keyword-seeds")
    public Map<String, Object> keywordSeeds(@RequestBody Map<String, Object> req) {
        String topic = String.valueOf(req.getOrDefault("topic", "")).trim();
        if (topic.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "주제를 입력해주세요.");
        }
        List<Message> input = List.of(
                new Message("system", Prompts.SEED_SYSTEM),
                new Message("user", "주제: " + topic)
        );
        String out = openai.createResponse(input, "low", "seeds", openai.parse(Prompts.SEED_SCHEMA));
        JsonNode parsed = openai.parse(out);

        List<String> seeds = new ArrayList<>();
        JsonNode arr = parsed.get("seeds");
        if (arr != null && arr.isArray()) {
            for (JsonNode s : arr) {
                String v = s.asText("").trim();
                if (!v.isEmpty()) seeds.add(v);
            }
        }
        if (seeds.size() > 5) seeds = seeds.subList(0, 5);
        return Map.of("seeds", seeds);
    }

    // ───────── 트렌드 그래프 ─────────
    @PostMapping("/trend")
    public Map<String, Object> trend(@RequestBody Map<String, Object> req, HttpServletRequest http) {
        RateLimiter.Result rl = rateLimiter.check("trend:" + clientIp(http), 20, 60_000);
        if (!rl.ok()) {
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,
                    "요청이 너무 많아요. " + rl.retryAfterSec() + "초 후 다시 시도해주세요.");
        }
        String keyword = String.valueOf(req.getOrDefault("keyword", "")).trim();
        if (keyword.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "키워드가 필요합니다.");
        }
        JsonNode series = datalab.trend(keyword);
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("keyword", keyword);
        res.put("series", series);
        return res;
    }
}
