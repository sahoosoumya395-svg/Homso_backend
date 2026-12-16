
package com.homso.service;

import com.homso.dto.AreaRequestDto;
import com.homso.dto.AreaResponseDto;

import java.util.List;

public interface AreaService {

    AreaResponseDto createArea(AreaRequestDto request);

    List<AreaResponseDto> getAllAreas();

    AreaResponseDto getAreaById(Long areaId);

    List<AreaResponseDto> getActiveAreasByCity(String city);

    AreaResponseDto updateArea(
            Long areaId,
            AreaRequestDto request
    );

    void deactivateArea(Long areaId);
}
