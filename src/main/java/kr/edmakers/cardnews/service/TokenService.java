package kr.edmakers.cardnews.service;

import jakarta.transaction.Transactional;
import kr.edmakers.cardnews.domain.Profile;
import kr.edmakers.cardnews.repository.ProfileRepository;
import kr.edmakers.cardnews.security.CurrentUser;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

/** 생성 API 1회당 토큰 1개 차감. (기존 Supabase consume_token RPC 대체) */
@Service
public class TokenService {

    private final ProfileRepository profiles;
    private final CurrentUser currentUser;

    public TokenService(ProfileRepository profiles, CurrentUser currentUser) {
        this.profiles = profiles;
        this.currentUser = currentUser;
    }

    /** 토큰 1개 차감. 실패 시 적절한 HTTP 상태로 예외. 성공 시 남은 토큰 수 반환. */
    @Transactional
    public int consume() {
        Profile p = currentUser.require();
        if (!"approved".equals(p.getStatus())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "승인된 계정만 사용할 수 있어요.");
        }
        if (p.getTokensUsed() >= p.getTokenLimit()) {
            throw new ResponseStatusException(HttpStatus.PAYMENT_REQUIRED,
                    "생성 가능 횟수를 모두 사용했어요. 관리자에게 문의해주세요.");
        }
        p.setTokensUsed(p.getTokensUsed() + 1);
        profiles.save(p);
        return p.getTokenLimit() - p.getTokensUsed();
    }
}
