package kr.edmakers.cardnews.service;

import com.fasterxml.jackson.databind.JsonNode;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 네이버 키워드도구 응답 파싱 + 황금키워드 점수화. (기존 src/lib/keywords.js 포팅)
 */
public final class KeywordScoring {
    private KeywordScoring() {}

    // 황금키워드 임계값
    public static final int GOLDEN_MIN = 500;
    public static final int GOLDEN_MAX = 10000;

    private static final Map<String, Integer> COMP_RANK = Map.of("낮음", 0, "중간", 1, "높음", 2);

    public record Row(String keyword, int pc, int mobile, int total, String comp, boolean golden) {}

    /** "< 10" 같은 문자열은 5로 안전 변환, 쉼표 허용. */
    public static int toNum(JsonNode v) {
        if (v == null || v.isNull()) return 5;
        if (v.isNumber()) return v.asInt();
        String s = v.asText("").trim().replace(",", "");
        return s.matches("\\d+") ? Integer.parseInt(s) : 5;
    }

    public static List<Row> parse(JsonNode keywordList) {
        List<Row> rows = new ArrayList<>();
        if (keywordList == null || !keywordList.isArray()) return rows;
        for (JsonNode k : keywordList) {
            int pc = toNum(k.get("monthlyPcQcCnt"));
            int mobile = toNum(k.get("monthlyMobileQcCnt"));
            int total = pc + mobile;
            String comp = k.path("compIdx").asText("-");
            boolean golden = total >= GOLDEN_MIN && total <= GOLDEN_MAX
                    && ("낮음".equals(comp) || "중간".equals(comp));
            rows.add(new Row(k.path("relKeyword").asText(""), pc, mobile, total, comp, golden));
        }
        return rows;
    }

    /** 황금키워드 먼저(경쟁 낮은 순), 그다음 검색량 높은 순. */
    public static List<Row> sortGolden(List<Row> rows) {
        List<Row> copy = new ArrayList<>(rows);
        copy.sort((a, b) -> {
            if (a.golden() != b.golden()) return a.golden() ? -1 : 1;
            int ca = COMP_RANK.getOrDefault(a.comp(), 9);
            int cb = COMP_RANK.getOrDefault(b.comp(), 9);
            if (a.golden() && b.golden() && ca != cb) return Integer.compare(ca, cb);
            return Integer.compare(b.total(), a.total());
        });
        return copy;
    }
}
