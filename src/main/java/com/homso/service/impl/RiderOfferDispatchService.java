package com.homso.service.impl;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.homso.service.RiderPickupOfferService;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class RiderOfferDispatchService {

    private final RiderPickupOfferService offerService;

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void dispatchNext(Long pickupId) {

        offerService.dispatchOffer(pickupId);
    }
}