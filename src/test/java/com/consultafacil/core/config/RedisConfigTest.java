package com.consultafacil.core.config;

import com.consultafacil.api.dto.schedule.ProfessionalScheduleResponseDTO;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.serializer.RedisSerializer;
import tools.jackson.databind.json.JsonMapper;

import java.time.LocalTime;
import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

class RedisConfigTest {

    @Test
    void cachedListsSurviveARoundTrip() {
        RedisSerializer<Object> serializer = RedisConfig.serializer(JsonMapper.builder().build()
                .getTypeFactory().constructCollectionType(List.class, ProfessionalScheduleResponseDTO.class));
        List<ProfessionalScheduleResponseDTO> schedule = Stream.of(ProfessionalScheduleResponseDTO.builder()
                .dayOfWeek("MONDAY")
                .startTime(LocalTime.of(8, 0))
                .endTime(LocalTime.of(18, 0))
                .isActive(true)
                .build()).toList();

        assertThat(serializer.deserialize(serializer.serialize(schedule))).isEqualTo(schedule);
        assertThat(serializer.deserialize(serializer.serialize(List.of()))).isEqualTo(List.of());
    }
}
