package com.consultafacil.api.dto.plan;

import com.consultafacil.domain.enums.PlanStatus;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

@Data
public class UpdatePlanDTO {
    @Size(min = 2, max = 100, message = "name deve ter entre 2 e 100 caracteres")
    private String name;

    private String description;

    @DecimalMin(value = "0.00", inclusive = true, message = "price deve ser maior ou igual a zero")
    private BigDecimal price;

    private List<String> features;
    private Integer maxAppointments;
    private PlanStatus status;
    private Integer displayOrder;
}
