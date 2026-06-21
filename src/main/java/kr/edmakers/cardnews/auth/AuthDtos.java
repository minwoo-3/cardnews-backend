package kr.edmakers.cardnews.auth;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class AuthDtos {

    public record SignupRequest(
            @Email @NotBlank String email,
            @NotBlank @Size(min = 6, message = "비밀번호는 6자 이상이어야 해요.") String password
    ) {}

    public record SigninRequest(
            @Email @NotBlank String email,
            @NotBlank String password
    ) {}

    /** 로그인 응답: 토큰 + 프로필 요약 */
    public record AuthResponse(String token, ProfileResponse profile) {}

    public record ProfileResponse(
            String id, String email, String status,
            int tokenLimit, int tokensUsed, boolean isAdmin
    ) {}
}
