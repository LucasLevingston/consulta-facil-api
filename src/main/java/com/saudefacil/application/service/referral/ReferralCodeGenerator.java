package com.saudefacil.application.service.referral;

import com.saudefacil.domain.entity.ReferralCode;
import com.saudefacil.domain.port.out.referral.ReferralCodeRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.security.SecureRandom;

@Component
@RequiredArgsConstructor
public class ReferralCodeGenerator {

    private static final String CODE_CHARS = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";
    private static final int CODE_LENGTH = 6;
    private static final SecureRandom RANDOM = new SecureRandom();

    private final ReferralCodeRepositoryPort referralCodeRepository;

    /**
     * referral_codes.user_id is UNIQUE (V46), so the user's row is reused when it exists,
     * which also preserves referrals.referral_code_id.
     */
    public ReferralCode generateAndSave(String userId) {
        ReferralCode referralCode = referralCodeRepository.findByUserId(userId)
                .orElseGet(() -> ReferralCode.builder().userId(userId).build());
        referralCode.setCode(generateUniqueCode());
        referralCode.setActive(true);
        return referralCodeRepository.save(referralCode);
    }

    private String generateUniqueCode() {
        for (int attempts = 0; attempts < 10; attempts++) {
            StringBuilder sb = new StringBuilder(CODE_LENGTH);
            for (int i = 0; i < CODE_LENGTH; i++) {
                sb.append(CODE_CHARS.charAt(RANDOM.nextInt(CODE_CHARS.length())));
            }
            String code = sb.toString();
            if (!referralCodeRepository.existsByCode(code)) {
                return code;
            }
        }
        throw new IllegalStateException("Não foi possível gerar código único");
    }
}
