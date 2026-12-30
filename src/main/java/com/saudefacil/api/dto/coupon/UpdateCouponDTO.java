package com.saudefacil.api.dto.coupon;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonSetter;
import com.saudefacil.domain.enums.CouponStatus;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class UpdateCouponDTO {
    private String description;
    private CouponStatus status;
    private LocalDateTime expiresAt;
    private Integer maxUses;

    /** True when the request names expiresAt, even as null: null then clears the stored date. */
    @JsonIgnore
    private boolean expiresAtProvided;

    @JsonSetter("expiresAt")
    public void setExpiresAt(LocalDateTime expiresAt) {
        this.expiresAt = expiresAt;
        this.expiresAtProvided = true;
    }
}
