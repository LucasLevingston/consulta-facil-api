package com.consultafacil.adapter.out.videocall;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Component
@ConfigurationProperties(prefix = "dailyco")
@Data
public class DailyCoProperties {
    private boolean enabled = false;
    private String apiKey;
    private String apiUrl = "https://api.daily.co/v1";
    private int roomExpiryMinutes = 90;
}
