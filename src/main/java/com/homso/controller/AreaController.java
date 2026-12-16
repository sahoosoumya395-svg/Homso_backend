
package com.homso.controller;

import com.homso.dto.AreaRequestDto;
import com.homso.dto.AreaResponseDto;
import com.homso.service.AreaService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/areas")
@RequiredArgsConstructor
public class AreaController {

    private final AreaService areaService;

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<AreaResponseDto> createArea(
            @Valid @RequestBody AreaRequestDto request) {

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(areaService.createArea(request));
    }

    @GetMapping
    public ResponseEntity<List<AreaResponseDto>> getAllAreas() {

        return ResponseEntity.ok(
                areaService.getAllAreas());
    }

    @GetMapping("/{areaId}")
    public ResponseEntity<AreaResponseDto> getAreaById(
            @PathVariable Long areaId) {

        return ResponseEntity.ok(
                areaService.getAreaById(areaId));
    }

    @GetMapping("/active")
    public ResponseEntity<List<AreaResponseDto>> getActiveAreasByCity(
            @RequestParam String city) {

        return ResponseEntity.ok(
                areaService.getActiveAreasByCity(city));
    }

    @PutMapping("/{areaId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<AreaResponseDto> updateArea(
            @PathVariable Long areaId,
            @Valid @RequestBody AreaRequestDto request) {

        return ResponseEntity.ok(
                areaService.updateArea(areaId, request));
    }

    @PatchMapping("/{areaId}/deactivate")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deactivateArea(
            @PathVariable Long areaId) {

        areaService.deactivateArea(areaId);

        return ResponseEntity.noContent().build();
    }
}
