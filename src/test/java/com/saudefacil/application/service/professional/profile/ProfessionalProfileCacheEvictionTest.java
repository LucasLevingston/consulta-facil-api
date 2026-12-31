package com.saudefacil.application.service.professional.profile;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;

import java.lang.reflect.Method;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * GET /professionals/{id} is cached in "professional-profile" (Redis, 5 min). Every write that changes
 * what that endpoint returns must evict the cache, otherwise the public page shows stale data
 * (e.g. an old consultation price, or a professional already rejected).
 */
class ProfessionalProfileCacheEvictionTest {

    private static final String CACHE = "professional-profile";
    private static final String BASE = "com.saudefacil.application.service.professional.";

    @Test
    void getById_isCachedInProfessionalProfileCache() throws ClassNotFoundException {
        Cacheable cacheable = findExecute(BASE + "profile.GetProfessionalByIdService").getAnnotation(Cacheable.class);
        assertThat(cacheable).isNotNull();
        assertThat(cacheable.value()).containsExactly(CACHE);
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "profile.SetConsultationPriceService",
            "profile.UpdateBioService",
            "profile.UpdateSocialLinksService",
            "profile.RejectApplicationService",
            "profile.ApproveApplicationService",
            "enrichment.UpdateAddressService",
            "enrichment.UpdateCouncilService",
            "enrichment.AddCertificateService",
            "enrichment.UpdateCertificateService",
            "enrichment.DeleteCertificateService",
            "enrichment.AddEducationService",
            "enrichment.UpdateEducationService",
            "enrichment.DeleteEducationService",
            "enrichment.AddExperienceService",
            "enrichment.UpdateExperienceService",
            "enrichment.DeleteExperienceService"
    })
    void profileWriters_evictProfessionalProfileCache(String relativeName) throws ClassNotFoundException {
        CacheEvict evict = findExecute(BASE + relativeName).getAnnotation(CacheEvict.class);
        assertThat(evict)
                .as("%s.execute must evict the professional-profile cache", relativeName)
                .isNotNull();
        assertThat(evict.value()).containsExactly(CACHE);
        assertThat(evict.allEntries()).isTrue();
    }

    private static Method findExecute(String className) throws ClassNotFoundException {
        Class<?> type = Class.forName(className);
        for (Method m : type.getDeclaredMethods()) {
            if (m.getName().equals("execute")) {
                return m;
            }
        }
        throw new AssertionError("no execute() in " + className);
    }
}
