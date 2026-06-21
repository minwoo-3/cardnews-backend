package kr.edmakers.cardnews.repository;

import kr.edmakers.cardnews.domain.Profile;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface ProfileRepository extends JpaRepository<Profile, String> {
    Optional<Profile> findByEmail(String email);
    boolean existsByEmail(String email);
    List<Profile> findAllByOrderByCreatedAtDesc();
}
