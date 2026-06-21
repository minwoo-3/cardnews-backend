package kr.edmakers.cardnews.config;

import kr.edmakers.cardnews.domain.Profile;
import kr.edmakers.cardnews.repository.ProfileRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/** 기동 시 관리자 계정이 없으면 1개 생성. (운영에선 비번 환경변수로 변경) */
@Component
public class AdminBootstrap implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminBootstrap.class);

    private final ProfileRepository profiles;
    private final PasswordEncoder encoder;

    @Value("${app.admin.email}")
    private String adminEmail;
    @Value("${app.admin.password}")
    private String adminPassword;

    public AdminBootstrap(ProfileRepository profiles, PasswordEncoder encoder) {
        this.profiles = profiles;
        this.encoder = encoder;
    }

    @Override
    public void run(String... args) {
        String email = adminEmail.trim().toLowerCase();
        if (profiles.existsByEmail(email)) return;
        Profile admin = new Profile(email, encoder.encode(adminPassword));
        admin.setStatus("approved");
        admin.setAdmin(true);
        admin.setTokenLimit(999999);
        profiles.save(admin);
        log.info("관리자 계정 생성됨: {} (초기 비번은 즉시 변경 권장)", email);
    }
}
