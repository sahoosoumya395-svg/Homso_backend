
package com.homso.service.impl;

import com.homso.dto.AreaRequestDto;
import com.homso.dto.AreaResponseDto;
import com.homso.entity.Area;
import com.homso.repository.AreaRepository;
import com.homso.service.AreaService;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class AreaServiceImpl implements AreaService {

    private final AreaRepository areaRepository;

    @Override
    @Transactional
    public AreaResponseDto createArea(
            AreaRequestDto request) {

        String areaName = request.getAreaName().trim();
        String city = request.getCity().trim();

        if (areaRepository
                .existsByAreaNameIgnoreCaseAndCityIgnoreCase(
                        areaName, city)) {

            throw new IllegalArgumentException(
                    "Area already exists in this city");
        }

        Area area = Area.builder()
                .areaName(areaName)
                .city(city)
                .active(request.getActive() != null
                        ? request.getActive() : true)
                .build();

        return mapToResponse(areaRepository.save(area));
    }

    @Override
    @Transactional(readOnly = true)
    public List<AreaResponseDto> getAllAreas() {

        return areaRepository.findAll()
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public AreaResponseDto getAreaById(Long areaId) {

        Area area = findArea(areaId);

        return mapToResponse(area);
    }

    @Override
    @Transactional(readOnly = true)
    public List<AreaResponseDto> getActiveAreasByCity(
            String city) {

        return areaRepository
                .findByCityIgnoreCaseAndActiveTrue(city.trim())
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Override
    @Transactional
    public AreaResponseDto updateArea(
            Long areaId,
            AreaRequestDto request) {

        Area area = findArea(areaId);

        String areaName = request.getAreaName().trim();
        String city = request.getCity().trim();

        boolean changed =
                !area.getAreaName().equalsIgnoreCase(areaName)
                || !area.getCity().equalsIgnoreCase(city);

        if (changed && areaRepository
                .existsByAreaNameIgnoreCaseAndCityIgnoreCase(
                        areaName, city)) {

            throw new IllegalArgumentException(
                    "Area already exists in this city");
        }

        area.setAreaName(areaName);
        area.setCity(city);

        if (request.getActive() != null) {
            area.setActive(request.getActive());
        }

        return mapToResponse(areaRepository.save(area));
    }

    @Override
    @Transactional
    public void deactivateArea(Long areaId) {

        Area area = findArea(areaId);

        area.setActive(false);

        areaRepository.save(area);
    }

    private Area findArea(Long areaId) {

        return areaRepository.findById(areaId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Area not found with ID: "
                                        + areaId));
    }

    private AreaResponseDto mapToResponse(Area area) {

        return AreaResponseDto.builder()
                .areaId(area.getAreaId())
                .areaName(area.getAreaName())
                .city(area.getCity())
                .active(area.getActive())
                .build();
    }
}
