package dev.khmercraft.auth.repo;

import dev.khmercraft.auth.domain.EmailVerificationCode;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EmailVerificationCodeRepository extends JpaRepository<EmailVerificationCode, UUID> {
}
