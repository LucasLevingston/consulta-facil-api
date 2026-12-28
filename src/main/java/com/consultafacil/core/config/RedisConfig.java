package com.consultafacil.core.config;

import com.consultafacil.api.dto.professional.ProfessionalResponseDTO;
import com.consultafacil.api.dto.professionalservice.ProfessionalServiceResponseDTO;
import com.consultafacil.api.dto.schedule.ProfessionalScheduleResponseDTO;
import tools.jackson.databind.JavaType;
import tools.jackson.databind.json.JsonMapper;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.cache.RedisCacheManager;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.serializer.JacksonJsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext;
import org.springframework.data.redis.serializer.RedisSerializer;
import org.springframework.data.redis.serializer.StringRedisSerializer;

import java.time.Duration;
import java.util.List;
import java.util.Map;

@Configuration
@EnableCaching
@ConditionalOnProperty(name = "spring.cache.type", havingValue = "redis")
public class RedisConfig {

    private static final JsonMapper MAPPER = JsonMapper.builder().build();

    /**
     * Each cache declares the exact type it stores. Default typing is not used: it wrote no type
     * id for final classes (such as the lists returned by {@code Stream.toList()}), so every
     * second read of a cached list failed with a serialization error.
     */
    @Bean
    public RedisCacheManager cacheManager(RedisConnectionFactory factory) {
        Map<String, RedisCacheConfiguration> cacheConfigs = Map.of(
                "professional-services",
                config(listOf(ProfessionalServiceResponseDTO.class), Duration.ofMinutes(5)),
                "professional-profile",
                config(MAPPER.constructType(ProfessionalResponseDTO.class), Duration.ofMinutes(5)),
                "professional-schedule",
                config(listOf(ProfessionalScheduleResponseDTO.class), Duration.ofMinutes(10))
        );

        return RedisCacheManager.builder(factory)
                .withInitialCacheConfigurations(cacheConfigs)
                .disableCreateOnMissingCache()
                .build();
    }

    private static JavaType listOf(Class<?> element) {
        return MAPPER.getTypeFactory().constructCollectionType(List.class, element);
    }

    static RedisSerializer<Object> serializer(JavaType type) {
        return new JacksonJsonRedisSerializer<>(MAPPER, type);
    }

    private static RedisCacheConfiguration config(JavaType type, Duration ttl) {
        return RedisCacheConfiguration.defaultCacheConfig()
                // New prefix: entries written in the old format must not be read back.
                .computePrefixWith(name -> "v2::" + name + "::")
                .serializeKeysWith(RedisSerializationContext.SerializationPair.fromSerializer(new StringRedisSerializer()))
                .serializeValuesWith(RedisSerializationContext.SerializationPair.fromSerializer(serializer(type)))
                .disableCachingNullValues()
                .entryTtl(ttl);
    }
}
