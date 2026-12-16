
package com.homso.dto;

import com.homso.enums.RiderStatus;

import jakarta.validation.constraints.NotNull;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class RiderStatusRequestDto {

    @NotNull(message = "Rider status is required")
    private RiderStatus status;
}
