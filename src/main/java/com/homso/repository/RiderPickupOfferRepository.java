package com.homso.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.homso.entity.RiderPickupOffer;
import com.homso.entity.PickupRequest;
import com.homso.entity.Rider;
import com.homso.enums.RiderOfferStatus;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

@Repository
public interface RiderPickupOfferRepository
        extends JpaRepository<RiderPickupOffer, Long> {

    List<RiderPickupOffer> findByRiderAndStatus(
            Rider rider,
            RiderOfferStatus status);

    List<RiderPickupOffer> findByPickupRequest(
            PickupRequest pickupRequest);

    List<RiderPickupOffer> findByPickupRequestAndStatus(
            PickupRequest pickupRequest,
            RiderOfferStatus status);

    Optional<RiderPickupOffer> findByOfferIdAndRider(
            Long offerId,
            Rider rider);

    List<RiderPickupOffer> findByStatusAndExpiresAtBefore(
            RiderOfferStatus status,
            LocalDateTime currentTime);

    boolean existsByPickupRequestAndRider(
            PickupRequest pickupRequest,
            Rider rider);

    boolean existsByPickupRequestAndStatus(
            PickupRequest pickupRequest,
            RiderOfferStatus status);

    boolean existsByRiderAndStatus(
            Rider rider,
            RiderOfferStatus status);

    List<RiderPickupOffer>
        findByRiderAndStatusAndExpiresAtAfter(
            Rider rider,
            RiderOfferStatus status,
            LocalDateTime currentTime);
    
    @Query("""
    	    SELECT o.pickupRequest.pickupRequestId
    	    FROM RiderPickupOffer o
    	    WHERE o.offerId = :offerId
    	""")
    	Optional<Long> findPickupRequestIdByOfferId(
    	        @Param("offerId") Long offerId);
    
    @Query("""
    	    SELECT o.offerId
    	    FROM RiderPickupOffer o
    	    WHERE o.status = :status
    	      AND o.expiresAt <= :now
    	    ORDER BY o.pickupRequest.pickupRequestId, o.offerId
    	""")
    	List<Long> findExpiredOfferIds(
    	        @Param("status") RiderOfferStatus status,
    	        @Param("now") LocalDateTime now);
    
    
    
}