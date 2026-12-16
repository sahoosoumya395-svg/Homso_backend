package com.homso.controller;

import com.homso.dto.RiderPickupOfferResponseDto;
import com.homso.entity.Rider;
import com.homso.entity.User;
import com.homso.repository.RiderRepository;
import com.homso.repository.UserRepository;
import com.homso.service.RiderPickupOfferService;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/rider/offers")
@RequiredArgsConstructor
@PreAuthorize("hasRole('RIDER')")
public class RiderPickupOfferController {

    private final RiderPickupOfferService offerService;

    private final UserRepository userRepository;

    private final RiderRepository riderRepository;

    // ==========================================
    // 1. GET PENDING PICKUP OFFERS
    // ==========================================

    @GetMapping("/pending")
    public ResponseEntity<List<RiderPickupOfferResponseDto>>
            getPendingOffers(Authentication authentication) {

        Long riderId = getAuthenticatedRiderId(authentication);

        return ResponseEntity.ok(
                offerService.getPendingOffers(riderId)
        );
    }

    // ==========================================
    // 2. ACCEPT PICKUP OFFER
    // ==========================================

    @PostMapping("/{offerId}/accept")
    public ResponseEntity<Map<String, String>> acceptOffer(
            @PathVariable Long offerId,
            Authentication authentication) {

        Long riderId = getAuthenticatedRiderId(authentication);

        offerService.acceptOffer(offerId, riderId);

        return ResponseEntity.ok(
                Map.of(
                    "message",
                    "Pickup offer accepted successfully"
                )
        );
    }

    // ==========================================
    // 3. REJECT PICKUP OFFER
    // ==========================================

    @PostMapping("/{offerId}/reject")
    public ResponseEntity<Map<String, String>> rejectOffer(
            @PathVariable Long offerId,
            Authentication authentication) {

        Long riderId = getAuthenticatedRiderId(authentication);

        offerService.rejectOffer(offerId, riderId);

        return ResponseEntity.ok(
                Map.of(
                    "message",
                    "Pickup offer rejected successfully"
                )
        );
    }

    // ==========================================
    // 4. GET AUTHENTICATED RIDER ID
    // ==========================================

    private Long getAuthenticatedRiderId(
            Authentication authentication) {

        if (authentication == null
                || !authentication.isAuthenticated()) {

            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Authentication required"
            );
        }

        String email = authentication.getName();

        User user = userRepository.findByEmail(email)
                .orElseThrow(() ->
                    new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "Authenticated user not found"
                    )
                );

        if (!Boolean.TRUE.equals(user.getActive())) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "User account is inactive"
            );
        }

        Rider rider = riderRepository
                .findByUserUserId(user.getUserId())
                .orElseThrow(() ->
                    new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "Rider profile not found"
                    )
                );

        if (!Boolean.TRUE.equals(rider.getActive())) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Rider account is inactive"
            );
        }

        return rider.getRiderId();
    }
}