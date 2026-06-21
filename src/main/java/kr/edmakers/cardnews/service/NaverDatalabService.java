package kr.edmakers.cardnews.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

/**
 * 네이버 데이터랩 검색어 트렌드. (기존 src/app/api/trend/route.js 포팅)
 * 최근 1년 상대 검색 추이(월별). 진행 중인 이번 달은 부분 집계라 제외.
 */
@Service
public class NaverDatalabService {

    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    private final String clientId;
    private final String clientSecret;
    private final ObjectMapper om = new ObjectMapper();
    private final RestClient http = RestClient.create();

    public NaverDatalabService(
            @Value("${naver.datalab.client-id}") String clientId,
            @Value("${naver.datalab.client-secret}") String clientSecret) {
        this.clientId = clientId;
        this.clientSecret = clientSecret;
    }

    /** keyword 의 월별 트렌드 series(JsonNode 배열) 반환. 이번 달 제외. */
    public JsonNode trend(String keyword) {
        if (isBlank(clientId) || isBlank(clientSecret)) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
                    "DATALAB 환경변수가 설정되지 않았습니다.");
        }
        LocalDate end = LocalDate.now();
        LocalDate start = end.minusYears(1);

        ObjectNode body = om.createObjectNode();
        body.put("startDate", start.format(FMT));
        body.put("endDate", end.format(FMT));
        body.put("timeUnit", "month");
        ObjectNode group = body.putArray("keywordGroups").addObject();
        group.put("groupName", keyword);
        group.putArray("keywords").add(keyword);

        JsonNode data;
        try {
            data = http.post()
                    .uri("https://openapi.naver.com/v1/datalab/search")
                    .header("X-Naver-Client-Id", clientId)
                    .header("X-Naver-Client-Secret", clientSecret)
                    .header("Content-Type", "application/json")
                    .body(body.toString())
                    .retrieve()
                    .body(JsonNode.class);
        } catch (Exception e) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "데이터랩 오류: " + e.getMessage(), e);
        }

        var series = om.createArrayNode();
        String thisMonth = end.format(FMT).substring(0, 7); // YYYY-MM
        JsonNode rows = data == null ? null : data.path("results").path(0).path("data");
        if (rows != null && rows.isArray()) {
            for (JsonNode d : rows) {
                String period = d.path("period").asText("");
                if (period.length() >= 7 && period.substring(0, 7).equals(thisMonth)) continue;
                series.add(d);
            }
        }
        return series;
    }

    private static boolean isBlank(String s) { return s == null || s.isBlank(); }
}
