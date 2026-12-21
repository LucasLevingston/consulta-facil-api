package com.consultafacil.api.dto.billing.settings;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class UpdateBillingSettingsDTO {
    @NotBlank(message = "defaultCurrency é obrigatório")
    private String defaultCurrency;

    @NotBlank(message = "defaultGateway é obrigatório")
    private String defaultGateway;

    private String webhookSecret;

    @Min(value = 1, message = "pixExpirationMinutes deve ser no mínimo 1")
    private Integer pixExpirationMinutes;

    @Min(value = 1, message = "invoiceExpirationDays deve ser no mínimo 1")
    private Integer invoiceExpirationDays;

    @Min(value = 0, message = "defaultTrialDays não pode ser negativo")
    private Integer defaultTrialDays;
}
