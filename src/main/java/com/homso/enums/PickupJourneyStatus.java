package com.homso.enums;

public enum PickupJourneyStatus {

    // Rider accepted the pickup request
    RIDER_ASSIGNED,

    // Rider is travelling to patient's location
    RIDER_ON_THE_WAY,

    // Rider arrived at patient's location
    RIDER_ARRIVED,

    // Patient picked up from home
    PATIENT_PICKED_UP,

    // Patient reached hospital
    REACHED_HOSPITAL,

    // Patient is consulting the doctor
    CONSULTATION_IN_PROGRESS,

    // Doctor consultation completed
    CONSULTATION_COMPLETED,

    // Rider starts return journey
    RETURN_JOURNEY_STARTED,

    // Patient safely dropped at home
    PATIENT_DROPPED_HOME,

    // Complete pickup journey finished
    JOURNEY_COMPLETED
}