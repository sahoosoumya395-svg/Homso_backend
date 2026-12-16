package com.homso.service;

import java.util.List;

import com.homso.dto.RiderPickupOfferResponseDto;

public interface RiderPickupOfferService {

    // Dispatch offer to nearest eligible rider
    void dispatchOffer(Long pickupRequestId);

    // Rider accepts offer
    void acceptOffer(Long offerId, Long riderId);

    // Rider rejects offer
    void rejectOffer(Long offerId, Long riderId);

    // Get rider pending offers
    List<RiderPickupOfferResponseDto> getPendingOffers(
            Long riderId);
}