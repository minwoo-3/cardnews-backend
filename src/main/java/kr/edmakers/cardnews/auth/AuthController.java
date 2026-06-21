package kr.edmakers.cardnews.auth;

import jakarta.validation.Valid;
import kr.edmakers.cardnews.auth.AuthDtos.*;
import kr.edmakers.cardnews.domain.Profile;
import kr.edmakers.cardnews.repository.ProfileRepository;
import kr.edmakers.cardnews.security.CurrentUser;
import kr.edmakers.cardnews.security.JwtUtil;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final ProfileRepository profiles;
    private final PasswordEncoder encoder;
    private final JwtUtil jwt;
    private final CurrentUser currentUser;

    @Value("${app.signup.default-token-limit}")
    private int defaultTokenLimit;

    public AuthController(ProfileRepository profiles, PasswordEncoder encoder,
                          JwtUtil jwt, CurrentUser currentUser) {
        this.profiles = profiles;
        this.encoder = encoder;
        this.jwt = jwt;
        this.currentUser = currentUser;
    }

    /** 회원가입 — 기본 status=pending(관리자 승인 대기). */
    @PostMapping("/signup")
    public ProfileResponse signup(@Valid @RequestBody SignupRequest req) {
        String email = req.email().trim().toLowerCase();
        if (profiles.existsByEmail(email)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "이미 가입된 이메일이에요.");
        }
        Profile p = new Profile(email, encoder.encode(req.password()));
        p.setStatus("pending");
        p.setTokenLimit(defaultTokenLimit);
        profiles.save(p);
        return toResponse(p);
    }

    /** 로그인 — 승인된 계정만 토큰 발급. pending/rejected 는 사유와 함께 거부. */
    @PostMapping("/signin")
    public AuthResponse signin(@Valid @RequestBody SigninRequest req) {
        String email = req.email().trim().toLowerCase();
        Profile p = profiles.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "이메일 또는 비밀번호가 올바르지 않아요."));
        if (!encoder.matches(req.password(), p.getPasswordHash())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "이메일 또는 비밀번호가 올바르지 않아요.");
        }
        if ("pending".equals(p.getStatus())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "관리자 승인 후 이용 가능해요. 승인되면 안내드릴게요.");
        }
        if ("rejected".equals(p.getStatus())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "계정 승인이 거부됐습니다. 관리자에게 문의하세요.");
        }
        String token = jwt.generate(p.getId(), p.getEmail(), p.isAdmin());
        return new AuthResponse(token, toResponse(p));
    }

    /** 내 프로필 (기존 /api/auth/profile 대체) */
    @GetMapping("/profile")
    public ProfileResponse profile() {
        return toResponse(currentUser.require());
    }

    static ProfileResponse toResponse(Profile p) {
        return new ProfileResponse(p.getId(), p.getEmail(), p.getStatus(),
                p.getTokenLimit(), p.getTokensUsed(), p.isAdmin());
    }
}
