
package com.homso.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class RiderRequestDto {

    @NotNull(message = "Area ID is required")
    private Long areaId;

    @NotBlank(message = "Vehicle number is required")
    @Size(max = 30)
    private String vehicleNumber;

    @NotBlank(message = "Vehicle type is required")
    @Size(max = 50)
    private String vehicleType;

    @NotBlank(message = "Driving license number is required")
    @Size(max = 50)
    private String drivingLicenseNumber;
}
