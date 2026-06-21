package kr.edmakers.cardnews.security;

import kr.edmakers.cardnews.domain.Profile;
import kr.edmakers.cardnews.repository.ProfileRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

/** SecurityContext 에서 현재 로그인 사용자(Profile)를 꺼내는 헬퍼. */
@Component
public class CurrentUser {

    private final ProfileRepository profiles;

    public CurrentUser(ProfileRepository profiles) {
        this.profiles = profiles;
    }

    public String idOrNull() {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || auth.getPrincipal() == null) return null;
        Object p = auth.getPrincipal();
        return (p instanceof String s && !"anonymousUser".equals(s)) ? s : null;
    }

    public Profile require() {
        String id = idOrNull();
        if (id == null) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "인증이 필요합니다.");
        return profiles.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "인증이 필요합니다."));
    }
}
