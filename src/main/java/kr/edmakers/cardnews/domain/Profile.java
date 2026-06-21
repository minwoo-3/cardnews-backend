package kr.edmakers.cardnews.domain;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

/**
 * 회원 + 토큰/승인 상태. (기존 Supabase profiles 테이블 대체)
 * status: pending / approved / rejected
 */
@Entity
@Table(name = "profiles")
public class Profile {

    @Id
    @Column(length = 36)
    private String id = UUID.randomUUID().toString();

    @Column(nullable = false, unique = true)
    private String email;

    @Column(nullable = false)
    private String passwordHash;

    @Column(nullable = false)
    private String status = "pending";

    @Column(nullable = false)
    private int tokenLimit = 0;

    @Column(nullable = false)
    private int tokensUsed = 0;

    @Column(nullable = false)
    private boolean isAdmin = false;

    @Column(nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    public Profile() {}

    public Profile(String email, String passwordHash) {
        this.email = email;
        this.passwordHash = passwordHash;
    }

    // getters / setters
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getPasswordHash() { return passwordHash; }
    public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public int getTokenLimit() { return tokenLimit; }
    public void setTokenLimit(int tokenLimit) { this.tokenLimit = tokenLimit; }
    public int getTokensUsed() { return tokensUsed; }
    public void setTokensUsed(int tokensUsed) { this.tokensUsed = tokensUsed; }
    public boolean isAdmin() { return isAdmin; }
    public void setAdmin(boolean admin) { isAdmin = admin; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
