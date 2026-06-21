package kr.edmakers.cardnews.admin;

import kr.edmakers.cardnews.domain.Profile;
import kr.edmakers.cardnews.repository.ProfileRepository;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.List;
import java.util.Map;

/**
 * 관리자 전용 (SecurityConfig 에서 ROLE_ADMIN 강제).
 * 기존 admin_get_profiles / admin_update_profile RPC 대체.
 */
@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final ProfileRepository profiles;

    public AdminController(ProfileRepository profiles) {
        this.profiles = profiles;
    }

    public record UserRow(String id, String email, String status,
                          int tokenLimit, int tokensUsed, boolean isAdmin, Instant createdAt) {}

    @GetMapping("/users")
    public Map<String, List<UserRow>> users() {
        List<UserRow> rows = profiles.findAllByOrderByCreatedAtDesc().stream()
                .map(p -> new UserRow(p.getId(), p.getEmail(), p.getStatus(),
                        p.getTokenLimit(), p.getTokensUsed(), p.isAdmin(), p.getCreatedAt()))
                .toList();
        return Map.of("users", rows);
    }

    public record UpdateRequest(String id, String status, Integer tokenLimit,
                                Integer tokensUsed, Boolean isAdmin) {}

    @PatchMapping("/update-user")
    public Map<String, Boolean> update(@RequestBody UpdateRequest req) {
        if (req.id() == null || req.id().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "id가 필요합니다.");
        }
        Profile p = profiles.findById(req.id())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "회원을 찾을 수 없어요."));
        if (req.status() != null) p.setStatus(req.status());
        if (req.tokenLimit() != null) p.setTokenLimit(req.tokenLimit());
        if (req.tokensUsed() != null) p.setTokensUsed(req.tokensUsed());
        if (req.isAdmin() != null) p.setAdmin(req.isAdmin());
        profiles.save(p);
        return Map.of("ok", true);
    }
}
