package com.homso.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.homso.entity.PickupJourneyHistory;

public interface PickupJourneyHistoryRepository
        extends JpaRepository<PickupJourneyHistory, Long> {

    List<PickupJourneyHistory>
        findByPickupRequestPickupRequestIdOrderByUpdatedAtAscHistoryIdAsc(
            Long pickupRequestId
        );
}