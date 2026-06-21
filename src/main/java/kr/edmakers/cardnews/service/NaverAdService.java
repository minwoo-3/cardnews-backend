package kr.edmakers.cardnews.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.util.UriComponentsBuilder;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Map;

/**
 * 네이버 검색광고 API 호출 헬퍼 (서버 전용).
 * 시그니처: `${timestamp}.${method}.${uri}` 를 비밀키로 HMAC-SHA256 → base64.
 * (기존 src/lib/naverAd.js 포팅 — uri 는 쿼리 제외 경로만 서명)
 */
@Service
public class NaverAdService {

    private static final String BASE = "https://api.naver.com";

    private final String customerId;
    private final String apiKey;
    private final String secretKey;
    private final ObjectMapper om = new ObjectMapper();
    private final RestClient http = RestClient.create();

    public NaverAdService(
            @Value("${naver.ad.customer-id}") String customerId,
            @Value("${naver.ad.api-key}") String apiKey,
            @Value("${naver.ad.secret-key}") String secretKey) {
        this.customerId = customerId;
        this.apiKey = apiKey;
        this.secretKey = secretKey;
    }

    private void requireCreds() {
        if (isBlank(customerId) || isBlank(apiKey) || isBlank(secretKey)) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
                    "NAVER_AD_* 환경변수가 설정되지 않았습니다.");
        }
    }

    private String makeSignature(String timestamp, String method, String uri) {
        try {
            String message = timestamp + "." + method + "." + uri;
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secretKey.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return Base64.getEncoder().encodeToString(mac.doFinal(message.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "서명 생성 실패", e);
        }
    }

    /** 검색광고 GET 호출. uri = 경로(쿼리 제외), query = 쿼리 파라미터. */
    public JsonNode callAdApi(String uri, Map<String, String> query) {
        requireCreds();
        String timestamp = String.valueOf(System.currentTimeMillis());
        String signature = makeSignature(timestamp, "GET", uri);

        UriComponentsBuilder b = UriComponentsBuilder.fromHttpUrl(BASE + uri);
        query.forEach(b::queryParam);
        String url = b.build().toUriString();

        try {
            return http.get()
                    .uri(url)
                    .header("X-Timestamp", timestamp)
                    .header("X-API-KEY", apiKey)
                    .header("X-Customer", customerId)
                    .header("X-Signature", signature)
                    .retrieve()
                    .body(JsonNode.class);
        } catch (Exception e) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                    "네이버 API 오류: " + e.getMessage(), e);
        }
    }

    private static boolean isBlank(String s) { return s == null || s.isBlank(); }
}
