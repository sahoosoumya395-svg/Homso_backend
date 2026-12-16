
package com.homso.controller;

import com.homso.dto.RiderDashboardDto;
import com.homso.dto.RiderRequestDto;
import com.homso.dto.RiderResponseDto;
import com.homso.dto.RiderStatusRequestDto;

import com.homso.entity.User;
import com.homso.enums.RiderStatus;

import com.homso.repository.UserRepository;
import com.homso.service.RiderService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;

import org.springframework.web.bind.annotation.*;

import java.util.List;
import com.homso.dto.RiderLocationRequestDto;
import com.homso.dto.RiderLocationResponseDto;

@RestController
@RequestMapping("/api/riders")
@RequiredArgsConstructor
public class RiderController {

    private final RiderService riderService;
    private final UserRepository userRepository;
    

@PatchMapping("/me/location")
@PreAuthorize("hasRole('RIDER')")
public ResponseEntity<RiderLocationResponseDto>
        updateMyLocation(
                @Valid @RequestBody RiderLocationRequestDto request,
                Authentication authentication) {

	Long userId = getAuthenticatedUserId(authentication);

    return ResponseEntity.ok(
            riderService.updateRiderLocation(userId, request));
}

    
    
    


 // RIDER: Register own rider profile
 @PostMapping("/register")
 @PreAuthorize("hasRole('RIDER')")
 public ResponseEntity<RiderDashboardDto> registerRider(
         @Valid @RequestBody RiderRequestDto request,
         Authentication authentication) {

     Long userId = getAuthenticatedUserId(authentication);

     RiderResponseDto response =
             riderService.registerRider(userId, request);

     return ResponseEntity
             .status(HttpStatus.CREATED)
             .body(toDashboardDto(response));
 }


    // ADMIN: Get all riders
    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<RiderResponseDto>> getAllRiders() {

        return ResponseEntity.ok(
                riderService.getAllRiders());
    }

    // ADMIN: Get online riders
    @GetMapping("/online")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<RiderResponseDto>> getOnlineRiders() {

        return ResponseEntity.ok(
                riderService.getOnlineRiders());
    }

    // RIDER: Get own profile
    @GetMapping("/me")
    @PreAuthorize("hasRole('RIDER')")
    public ResponseEntity<RiderResponseDto> getMyProfile(
            Authentication authentication) {

        Long userId = getAuthenticatedUserId(authentication);

        return ResponseEntity.ok(
                riderService.getRiderByUserId(userId));
    }

    // RIDER: Go ONLINE or OFFLINE
    @PatchMapping("/me/status")
    @PreAuthorize("hasRole('RIDER')")
    public ResponseEntity<RiderResponseDto> updateMyStatus(
            @Valid @RequestBody RiderStatusRequestDto request,
            Authentication authentication) {

        Long userId = getAuthenticatedUserId(authentication);

        RiderStatus status = request.getStatus();

        return ResponseEntity.ok(
                riderService.updateRiderStatus(userId, status));
    }

    // ADMIN: Get rider by ID
    @GetMapping("/{riderId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<RiderResponseDto> getRiderById(
            @PathVariable Long riderId) {

        return ResponseEntity.ok(
                riderService.getRiderById(riderId));
    }

    // ADMIN: Activate or deactivate rider
    @PatchMapping("/{riderId}/active")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<RiderResponseDto> updateActiveStatus(
            @PathVariable Long riderId,
            @RequestParam Boolean active) {

        return ResponseEntity.ok(
                riderService.updateRiderActiveStatus(
                        riderId, active));
    }

    // Get user ID from authenticated JWT identity
    private Long getAuthenticatedUserId(
            Authentication authentication) {

        if (authentication == null
                || !authentication.isAuthenticated()) {
            throw new AccessDeniedException(
                    "Authentication is required");
        }

        String email = authentication.getName();

        User user = userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new AccessDeniedException(
                                "Authenticated user not found"));

        return user.getUserId();
    }
    
    
    

private RiderDashboardDto toDashboardDto(
        RiderResponseDto response) {

    return RiderDashboardDto.builder()
            .riderId(response.getRiderId())
            .riderName(response.getRiderName())
            .areaName(response.getAreaName())
            .vehicleType(response.getVehicleType())
            .status(response.getStatus())
            .build();
}

}
