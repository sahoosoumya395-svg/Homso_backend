
package com.homso.dto;

import java.time.LocalDateTime;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RiderLocationResponseDto {

    private Long riderId;

    private Double latitude;

    private Double longitude;

    private LocalDateTime lastLocationUpdatedAt;

    private String message;
}


